package fr.lns.agripartage.api.reservation;

import fr.lns.agripartage.api.commun.Identifiants;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.materiel.Materiel;
import fr.lns.agripartage.api.materiel.MaterielRepository;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneService;
import fr.lns.agripartage.api.securite.ControleAccesMetier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Cas d'utilisation des réservations : création, modification de période, confirmation par le responsable (RG24)
 * et annulation (RG23).
 */
@Service
@Transactional(readOnly = true)
public class ReservationService {

    private final ReservationRepository repository;
    private final MaterielRepository materielRepository;
    private final PersonneService personneService;
    private final ControleAccesMetier controleAcces;

    public ReservationService(ReservationRepository repository,
                              MaterielRepository materielRepository,
                              PersonneService personneService) {
        this(repository, materielRepository, personneService, (ControleAccesMetier) null);
    }

    @Autowired
    ReservationService(ReservationRepository repository,
                       MaterielRepository materielRepository,
                       PersonneService personneService,
                       ObjectProvider<ControleAccesMetier> accesProvider) {
        this(repository, materielRepository, personneService,
                accesProvider != null ? accesProvider.getIfAvailable() : null);
    }

    private ReservationService(ReservationRepository repository,
                               MaterielRepository materielRepository,
                               PersonneService personneService,
                               ControleAccesMetier controleAcces) {
        this.repository = repository;
        this.materielRepository = materielRepository;
        this.personneService = personneService;
        this.controleAcces = controleAcces;
    }

    public List<Reservation> lister() {
        List<Reservation> reservations = repository.findAll(Sort.by("dateDemande"));
        if (controleAcces == null) {
            return reservations;
        }
        return reservations.stream()
                .filter(controleAcces::peutVoirReservation)
                .toList();
    }

    public List<Reservation> listerParMateriel(String numInventaire) {
        chargerMateriel(numInventaire);
        List<Reservation> reservations = repository.findByMaterielNumInventaireOrderByDateDemandeAsc(numInventaire.strip());
        if (controleAcces == null) {
            return reservations;
        }
        return reservations.stream()
                .filter(controleAcces::peutVoirReservation)
                .toList();
    }

    public Reservation trouver(String numReservation) {
        Reservation reservation = repository.findAvecDetailsByNumReservation(numReservation)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Aucune réservation avec le numéro " + numReservation));
        if (controleAcces != null) {
            controleAcces.verifierAccesReservation(reservation);
        }
        return reservation;
    }

    /** {@code statut} et {@code dureeHeures} du DTO sont ignorés : une réservation naît toujours {@code DEMANDEE}. */
    @Transactional
    public Reservation creer(ReservationDTO donnees) {
        Materiel materiel = chargerMateriel(donnees.numInventaireMateriel());
        Personne demandeur = chargerDemandeur(donnees.idDemandeur());
        if (controleAcces != null) {
            controleAcces.verifierCreationReservation(demandeur);
        }
        LocalDateTime dateDemande = donnees.dateDemande() != null ? donnees.dateDemande() : LocalDateTime.now();

        Reservation reservation = new Reservation(
                donnees.numReservation(), materiel, demandeur, dateDemande, donnees.debut(), donnees.fin());
        if (repository.existsById(reservation.getNumReservation())) {
            throw new IllegalStateException(
                    "Une réservation avec le numéro " + reservation.getNumReservation() + " existe déjà");
        }
        return repository.save(reservation);
    }

    /**
     * Met à jour la période d'une réservation {@code DEMANDEE}. Le matériel, le demandeur, le statut et la date
     * de demande sont figés : une tentative de changement de matériel, demandeur ou statut est refusée (409).
     */
    @Transactional
    public Reservation modifier(String numReservation, ReservationDTO donnees) {
        Identifiants.verifierCoherence("Le numéro de réservation", numReservation, donnees.numReservation());
        Reservation reservation = trouver(numReservation);
        verifierChampsFigesInchanges(reservation, donnees);
        reservation.modifierPeriode(donnees.debut(), donnees.fin());
        return reservation;
    }

    @Transactional
    public Reservation confirmer(String numReservation, Integer idConfirmateur) {
        Reservation reservation = trouver(numReservation);
        Integer idConfirmateurEffectif = controleAcces == null
                ? idConfirmateur
                : controleAcces.resoudreEtVerifierConfirmateur(reservation, idConfirmateur);
        if (idConfirmateurEffectif == null) {
            throw new IllegalArgumentException("L'identifiant de la personne qui confirme est obligatoire");
        }
        Personne confirmateur = personneService.trouver(idConfirmateurEffectif);
        reservation.confirmer(confirmateur);
        return reservation;
    }

    @Transactional
    public Reservation annuler(String numReservation) {
        Reservation reservation = trouver(numReservation);
        reservation.annuler();
        return reservation;
    }

    @Transactional
    public void supprimer(String numReservation) {
        repository.delete(trouver(numReservation));
    }

    private Materiel chargerMateriel(String numInventaire) {
        if (numInventaire == null || numInventaire.isBlank()) {
            throw new IllegalArgumentException("Le numéro d'inventaire du matériel est obligatoire");
        }
        String numero = numInventaire.strip();
        return materielRepository.findById(numero)
                .orElseThrow(() -> new RessourceIntrouvableException("Aucun matériel avec le numéro " + numero));
    }

    private Personne chargerDemandeur(Integer idDemandeur) {
        if (idDemandeur == null) {
            throw new IllegalArgumentException("L'identifiant du demandeur est obligatoire");
        }
        return personneService.trouver(idDemandeur);
    }

    private static void verifierChampsFigesInchanges(Reservation reservation, ReservationDTO donnees) {
        if (donnees.numInventaireMateriel() != null
                && !donnees.numInventaireMateriel().equals(reservation.getMateriel().getNumInventaire())) {
            throw new IllegalStateException("Le matériel d'une réservation ne peut pas être modifié");
        }
        if (donnees.idDemandeur() != null
                && !donnees.idDemandeur().equals(reservation.getDemandeur().getId())) {
            throw new IllegalStateException("Le demandeur d'une réservation ne peut pas être modifié");
        }
        if (donnees.statut() != null && donnees.statut() != reservation.getStatut()) {
            throw new IllegalStateException(
                    "Le statut d'une réservation se modifie via les opérations confirmer ou annuler (RG23)");
        }
    }
}
