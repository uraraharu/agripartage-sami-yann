package fr.lns.agripartage.api.bontravail;

import fr.lns.agripartage.api.commun.Identifiants;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.materiel.Materiel;
import fr.lns.agripartage.api.materiel.MaterielRepository;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneService;
import fr.lns.agripartage.api.reservation.Reservation;
import fr.lns.agripartage.api.reservation.ReservationService;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.salarie.SalarieService;
import fr.lns.agripartage.api.securite.ControleAccesMetier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.List;
import java.util.Objects;

/**
 * Cas d'utilisation des bons de travail : saisie après utilisation, correction, rattachement à une réservation
 * et affectation d'un chauffeur. Les règles (RG26 à RG37) sont contrôlées par {@link BonTravail}.
 * <p>
 * Les bons renvoyés ont leurs données de calcul (tarifs de la catégorie, taux du chauffeur) chargées dans la
 * transaction, pour que le montant HT puisse être calculé ensuite par le controller.
 */
@Service
@Transactional(readOnly = true)
public class BonTravailService {

    private static final Sort TRI_PAR_DATE = Sort.by("dateBon", "numBon");

    private final BonTravailRepository repository;
    private final MaterielRepository materielRepository;
    private final PersonneService personneService;
    private final ReservationService reservationService;
    private final SalarieService salarieService;
    private final ControleAccesMetier controleAcces;

    public BonTravailService(BonTravailRepository repository,
                             MaterielRepository materielRepository,
                             PersonneService personneService,
                             ReservationService reservationService,
                             SalarieService salarieService) {
        this(repository, materielRepository, personneService, reservationService, salarieService,
                (ControleAccesMetier) null);
    }

    @Autowired
    BonTravailService(BonTravailRepository repository,
                      MaterielRepository materielRepository,
                      PersonneService personneService,
                      ReservationService reservationService,
                      SalarieService salarieService,
                      ObjectProvider<ControleAccesMetier> accesProvider) {
        this(repository, materielRepository, personneService, reservationService, salarieService,
                accesProvider != null ? accesProvider.getIfAvailable() : null);
    }

    private BonTravailService(BonTravailRepository repository,
                              MaterielRepository materielRepository,
                              PersonneService personneService,
                              ReservationService reservationService,
                              SalarieService salarieService,
                              ControleAccesMetier controleAcces) {
        this.repository = repository;
        this.materielRepository = materielRepository;
        this.personneService = personneService;
        this.reservationService = reservationService;
        this.salarieService = salarieService;
        this.controleAcces = controleAcces;
    }

    public List<BonTravail> lister() {
        List<BonTravail> bons = repository.findAll(TRI_PAR_DATE);
        if (controleAcces != null) {
            bons = bons.stream()
                    .filter(controleAcces::peutVoirBonTravail)
                    .toList();
        }
        return preparer(bons);
    }

    public List<BonTravail> listerParMateriel(String numInventaire) {
        Materiel materiel = chargerMateriel(numInventaire);
        List<BonTravail> bons = repository.findByMaterielNumInventaireOrderByDateBonAscNumBonAsc(materiel.getNumInventaire());
        if (controleAcces != null) {
            bons = bons.stream()
                    .filter(controleAcces::peutVoirBonTravail)
                    .toList();
        }
        return preparer(bons);
    }

    public BonTravail trouver(String numBon) {
        BonTravail bon = chargerBon(numBon);
        if (controleAcces != null) {
            controleAcces.verifierAccesBonTravail(bon);
        }
        return preparer(bon);
    }

    /**
     * Bons d'une exploitation datés du mois indiqué et pas encore facturés (RG45, RG46), triés par date puis
     * numéro : ce sont les bons de la facture mensuelle.
     *
     * @throws IllegalArgumentException si le SIRET ou le mois est absent
     */
    public List<BonTravail> listerAFacturer(String siret, YearMonth mois) {
        if (siret == null || siret.isBlank()) {
            throw new IllegalArgumentException("Le SIRET de l'exploitation est obligatoire");
        }
        if (mois == null) {
            throw new IllegalArgumentException("Le mois est obligatoire");
        }
        String siretNormalise = siret.strip();
        if (controleAcces != null) {
            controleAcces.verifierAccesExploitation(siretNormalise);
        }
        List<BonTravail> bons = repository
                .findByRedacteurExploitationSiretAndDateBonBetweenAndFactureIsNullOrderByDateBonAscNumBonAsc(
                        siretNormalise, mois.atDay(1), mois.atEndOfMonth());
        return preparer(bons);
    }

    /** {@code heuresMoteur} et {@code montantHT} du DTO sont ignorés (calculés). */
    @Transactional
    public BonTravail creer(BonTravailDTO donnees) {
        Materiel materiel = chargerMateriel(donnees.numInventaireMateriel());
        Personne redacteur = chargerRedacteur(donnees.idRedacteur());
        if (controleAcces != null) {
            controleAcces.verifierCreationBonTravail(redacteur);
        }
        BonTravail bon = new BonTravail(donnees.numBon(), materiel, redacteur, donnees.dateBon(),
                donnees.quantiteRealisee(), donnees.compteurDepart(), donnees.compteurRetour());
        if (repository.existsById(bon.getNumBon())) {
            throw new IllegalStateException("Un bon de travail avec le numéro " + bon.getNumBon() + " existe déjà");
        }
        bon.setCommuneTravail(donnees.communeTravail());
        bon.setObservations(donnees.observations());
        appliquerReservation(bon, donnees.numReservation());
        appliquerChauffeur(bon, donnees);
        return preparer(repository.save(bon));
    }

    /**
     * Corrige un bon. Le numéro de l'URL fait foi ; le matériel et la personne qui a rempli le bon sont figés
     * (changement refusé, 409). La réservation et le chauffeur sont remplacés par ceux du DTO (absents = retirés).
     * En cas de donnée invalide, l'exception annule la transaction : rien n'est enregistré.
     */
    @Transactional
    public BonTravail modifier(String numBon, BonTravailDTO donnees) {
        Identifiants.verifierCoherence("Le numéro de bon", numBon, donnees.numBon());
        BonTravail bon = chargerBon(numBon);
        if (controleAcces != null) {
            controleAcces.verifierAccesBonTravail(bon);
        }
        verifierChampsFigesInchanges(bon, donnees);

        String nouvelleReservation = normaliser(donnees.numReservation());
        boolean changementReservation = !Objects.equals(numReservation(bon), nouvelleReservation);
        if (changementReservation) {
            bon.detacherReservation();
        }
        bon.retirerChauffeur();
        bon.modifierRealisation(donnees.dateBon(), donnees.quantiteRealisee(),
                donnees.compteurDepart(), donnees.compteurRetour());
        bon.setCommuneTravail(donnees.communeTravail());
        bon.setObservations(donnees.observations());
        if (changementReservation) {
            appliquerReservation(bon, nouvelleReservation);
        }
        appliquerChauffeur(bon, donnees);
        return preparer(bon);
    }

    @Transactional
    public void supprimer(String numBon) {
        BonTravail bon = chargerBon(numBon);
        if (controleAcces != null) {
            controleAcces.verifierAccesBonTravail(bon);
        }
        bon.detacherReservation();
        repository.delete(bon);
    }

    // ---------- Chargements ----------

    private BonTravail chargerBon(String numBon) {
        return repository.findAvecDetailsByNumBon(numBon)
                .orElseThrow(() -> new RessourceIntrouvableException("Aucun bon de travail avec le numéro " + numBon));
    }

    private Materiel chargerMateriel(String numInventaire) {
        String numero = normaliser(numInventaire);
        if (numero == null) {
            throw new IllegalArgumentException("Le numéro d'inventaire du matériel est obligatoire");
        }
        return materielRepository.findById(numero)
                .orElseThrow(() -> new RessourceIntrouvableException("Aucun matériel avec le numéro " + numero));
    }

    private Personne chargerRedacteur(Integer idRedacteur) {
        if (idRedacteur == null) {
            throw new IllegalArgumentException("L'identifiant de la personne qui remplit le bon est obligatoire");
        }
        return personneService.trouver(idRedacteur);
    }

    private void appliquerReservation(BonTravail bon, String numReservation) {
        String numero = normaliser(numReservation);
        if (numero != null) {
            Reservation reservation = reservationService.trouver(numero);
            bon.rattacherReservation(reservation);
        }
    }

    /** RG33 : heures chauffeur renseignées si et seulement si un chauffeur l'est. */
    private void appliquerChauffeur(BonTravail bon, BonTravailDTO donnees) {
        String matricule = normaliser(donnees.matriculeChauffeur());
        if (matricule == null) {
            if (donnees.heuresChauffeur() != null) {
                throw new IllegalArgumentException(
                        "Les heures du chauffeur ne peuvent être renseignées sans chauffeur (RG33)");
            }
            bon.retirerChauffeur();
            return;
        }
        Salarie chauffeur = salarieService.trouver(matricule);
        bon.affecterChauffeur(chauffeur, donnees.heuresChauffeur());
    }

    // ---------- Outils ----------

    private static void verifierChampsFigesInchanges(BonTravail bon, BonTravailDTO donnees) {
        String materielDemande = normaliser(donnees.numInventaireMateriel());
        if (materielDemande != null && !materielDemande.equals(bon.getMateriel().getNumInventaire())) {
            throw new IllegalStateException("Le matériel d'un bon de travail ne peut pas être modifié (RG28)");
        }
        if (donnees.idRedacteur() != null && !donnees.idRedacteur().equals(bon.getRedacteur().getId())) {
            throw new IllegalStateException(
                    "La personne qui a rempli un bon de travail ne peut pas être modifiée (RG28)");
        }
    }

    private static String numReservation(BonTravail bon) {
        return bon.getReservation() != null ? bon.getReservation().getNumReservation() : null;
    }

    /** Null ou blanc donne null ; sinon la valeur sans espaces autour. */
    private static String normaliser(String valeur) {
        return (valeur == null || valeur.isBlank()) ? null : valeur.strip();
    }

    /** Charge, dans la transaction, les tarifs et taux nécessaires au calcul du montant HT. */
    private static BonTravail preparer(BonTravail bon) {
        bon.montantCalculable();
        return bon;
    }

    private static List<BonTravail> preparer(List<BonTravail> bons) {
        bons.forEach(BonTravailService::preparer);
        return bons;
    }
}
