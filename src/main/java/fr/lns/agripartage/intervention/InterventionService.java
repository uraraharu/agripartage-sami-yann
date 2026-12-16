package fr.lns.agripartage.intervention;

import fr.lns.agripartage.bontravail.BonTravail;
import fr.lns.agripartage.bontravail.BonTravailService;
import fr.lns.agripartage.commun.Identifiants;
import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.materiel.Materiel;
import fr.lns.agripartage.materiel.MaterielRepository;
import fr.lns.agripartage.salarie.Salarie;
import fr.lns.agripartage.salarie.SalarieService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Cas d'utilisation des interventions d'atelier. Les règles métier (RG38 à RG41) sont portées par
 * {@link Intervention} ; le service charge les entités liées, orchestre et contrôle l'unicité de la fiche.
 */
@Service
@Transactional(readOnly = true)
public class InterventionService {

    private static final Sort TRI_PAR_DATE = Sort.by("dateIntervention", "numFicheAtelier");

    private final InterventionRepository repository;
    private final MaterielRepository materielRepository;
    private final SalarieService salarieService;
    private final BonTravailService bonTravailService;

    public InterventionService(InterventionRepository repository,
                               MaterielRepository materielRepository,
                               SalarieService salarieService,
                               BonTravailService bonTravailService) {
        this.repository = repository;
        this.materielRepository = materielRepository;
        this.salarieService = salarieService;
        this.bonTravailService = bonTravailService;
    }

    public List<Intervention> lister() {
        return preparer(repository.findAll(TRI_PAR_DATE));
    }

    public List<Intervention> listerParMateriel(String numInventaire) {
        Materiel materiel = chargerMateriel(numInventaire);
        return preparer(repository.findByMaterielNumInventaireOrderByDateInterventionAscNumFicheAtelierAsc(
                materiel.getNumInventaire()));
    }

    public Intervention trouver(String numFicheAtelier) {
        return preparer(chargerIntervention(numFicheAtelier));
    }

    /** {@code coutMainOeuvre} du DTO est ignoré (calculé). */
    @Transactional
    public Intervention creer(InterventionDTO donnees) {
        Materiel materiel = chargerMateriel(donnees.numInventaireMateriel());
        Salarie salarie = chargerSalarie(donnees.matriculeSalarie());
        BonTravail bon = chargerBonFacultatif(donnees.numBonTravail());
        Intervention intervention = new Intervention(
                donnees.numFicheAtelier(), materiel, salarie,
                donnees.dateIntervention(), donnees.type(), donnees.dureeHeures(),
                bon, donnees.montantFranchise());
        if (repository.existsById(intervention.getNumFicheAtelier())) {
            throw new IllegalStateException(
                    "Une intervention avec le numéro " + intervention.getNumFicheAtelier() + " existe déjà");
        }
        intervention.setDescription(donnees.description());
        return preparer(repository.save(intervention));
    }

    /**
     * Met à jour une intervention. Le numéro de fiche de l'URL fait foi ; le matériel est figé (409 si différent).
     * {@code coutMainOeuvre} du DTO est ignoré (calculé).
     */
    @Transactional
    public Intervention modifier(String numFicheAtelier, InterventionDTO donnees) {
        Identifiants.verifierCoherence("Le numéro de fiche d'atelier", numFicheAtelier, donnees.numFicheAtelier());
        Intervention intervention = chargerIntervention(numFicheAtelier);
        verifierMaterielInchange(intervention, donnees.numInventaireMateriel());
        Salarie salarie = chargerSalarie(donnees.matriculeSalarie());
        BonTravail bon = chargerBonFacultatif(donnees.numBonTravail());
        intervention.modifier(salarie, donnees.dateIntervention(), donnees.type(),
                donnees.dureeHeures(), donnees.description(), bon, donnees.montantFranchise());
        return preparer(intervention);
    }

    @Transactional
    public void supprimer(String numFicheAtelier) {
        Intervention intervention = chargerIntervention(numFicheAtelier);
        intervention.detacherDuBon();
        repository.delete(intervention);
    }

    // ---------- Chargements ----------

    private Intervention chargerIntervention(String numFicheAtelier) {
        return repository.findAvecDetailsByNumFicheAtelier(numFicheAtelier)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Aucune intervention avec le numéro " + numFicheAtelier));
    }

    private Materiel chargerMateriel(String numInventaire) {
        String numero = normaliser(numInventaire);
        if (numero == null) {
            throw new IllegalArgumentException("Le numéro d'inventaire du matériel est obligatoire (RG38)");
        }
        return materielRepository.findById(numero)
                .orElseThrow(() -> new RessourceIntrouvableException("Aucun matériel avec le numéro " + numero));
    }

    private Salarie chargerSalarie(String matricule) {
        String valeur = normaliser(matricule);
        if (valeur == null) {
            throw new IllegalArgumentException("Le matricule du salarié est obligatoire (RG38)");
        }
        return salarieService.trouver(valeur);
    }

    private BonTravail chargerBonFacultatif(String numBon) {
        String numero = normaliser(numBon);
        return numero != null ? bonTravailService.trouver(numero) : null;
    }

    private static void verifierMaterielInchange(Intervention intervention, String numInventaireDemande) {
        String demande = normaliser(numInventaireDemande);
        if (demande != null && !demande.equals(intervention.getMateriel().getNumInventaire())) {
            throw new IllegalStateException("Le matériel d'une intervention ne peut pas être modifié (RG38)");
        }
    }

    private static String normaliser(String valeur) {
        return (valeur == null || valeur.isBlank()) ? null : valeur.strip();
    }

    /** Initialise les taux horaires du salarié dans la transaction pour le calcul de main-d'œuvre en DTO. */
    private static Intervention preparer(Intervention intervention) {
        intervention.coutMainOeuvreCalculable();
        return intervention;
    }

    private static List<Intervention> preparer(List<Intervention> interventions) {
        interventions.forEach(InterventionService::preparer);
        return interventions;
    }
}
