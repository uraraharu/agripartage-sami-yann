package fr.lns.agripartage.api.intervention;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.bontravail.BonTravailService;
import fr.lns.agripartage.api.commun.Identifiants;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.materiel.Materiel;
import fr.lns.agripartage.api.materiel.MaterielRepository;
import fr.lns.agripartage.api.piece.Piece;
import fr.lns.agripartage.api.piece.PieceService;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.salarie.SalarieService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Cas d'utilisation des interventions d'atelier et des pièces consommées. Les règles métier (RG38 à RG44)
 * sont portées par {@link Intervention}, {@link UtilisationPiece} et {@link Piece}.
 */
@Service
@Transactional(readOnly = true)
public class InterventionService {

    private static final Sort TRI_PAR_DATE = Sort.by("dateIntervention", "numFicheAtelier");

    private final InterventionRepository repository;
    private final MaterielRepository materielRepository;
    private final SalarieService salarieService;
    private final BonTravailService bonTravailService;
    private final PieceService pieceService;

    public InterventionService(InterventionRepository repository,
                               MaterielRepository materielRepository,
                               SalarieService salarieService,
                               BonTravailService bonTravailService,
                               PieceService pieceService) {
        this.repository = repository;
        this.materielRepository = materielRepository;
        this.salarieService = salarieService;
        this.bonTravailService = bonTravailService;
        this.pieceService = pieceService;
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

    /** {@code coutPieces}, {@code coutMainOeuvre} et {@code coutTotal} du DTO sont ignorés (calculés). */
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
     * {@code coutPieces}, {@code coutMainOeuvre} et {@code coutTotal} du DTO sont ignorés (calculés).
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
        intervention.retirerToutesLesPieces();
        intervention.getMateriel().retirerIntervention(intervention);
        repository.delete(intervention);
    }

    // ---------- Pièces utilisées (RG42 à RG44) ----------

    public List<UtilisationPiece> listerPieces(String numFicheAtelier) {
        return chargerIntervention(numFicheAtelier).getUtilisationsPieces();
    }

    public UtilisationPiece trouverPiece(String numFicheAtelier, String refFournisseur) {
        Intervention intervention = chargerIntervention(numFicheAtelier);
        return intervention.getUtilisationsPieces().stream()
                .filter(u -> u.getPiece().getRefFournisseur().equals(refFournisseur))
                .findFirst()
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "La pièce " + refFournisseur + " n'est pas utilisée sur l'intervention " + numFicheAtelier));
    }

    /**
     * Enregistre l'utilisation d'une pièce sur l'intervention (RG42 à RG44).
     * {@code libellePiece}, {@code prixUnitaireApplique} et {@code sousTotal} du DTO sont ignorés :
     * le prix est copié depuis le catalogue de la pièce au moment de l'ajout.
     */
    @Transactional
    public UtilisationPiece ajouterPiece(String numFicheAtelier, UtilisationPieceDTO donnees) {
        String ref = exigerRefFournisseur(donnees.refFournisseur());
        int quantite = exigerQuantite(donnees.quantiteUtilisee());
        Intervention intervention = chargerIntervention(numFicheAtelier);
        Piece piece = pieceService.trouver(ref);
        return intervention.utiliserPiece(piece, quantite);
    }

    /**
     * Modifie la quantité utilisée d'une pièce sur l'intervention et ajuste son stock (RG42 à RG44).
     * Le prix unitaire figé lors de l'ajout reste inchangé.
     */
    @Transactional
    public UtilisationPiece modifierQuantitePiece(String numFicheAtelier, String refFournisseur,
                                                  UtilisationPieceDTO donnees) {
        Identifiants.verifierCoherence("La référence fournisseur", refFournisseur, donnees.refFournisseur());
        int quantite = exigerQuantite(donnees.quantiteUtilisee());
        Intervention intervention = chargerIntervention(numFicheAtelier);
        Piece piece = pieceService.trouver(refFournisseur);
        verifierPiecePresente(intervention, numFicheAtelier, refFournisseur);
        return intervention.modifierQuantitePiece(piece, quantite);
    }

    @Transactional
    public void retirerPiece(String numFicheAtelier, String refFournisseur) {
        Intervention intervention = chargerIntervention(numFicheAtelier);
        Piece piece = pieceService.trouver(refFournisseur);
        verifierPiecePresente(intervention, numFicheAtelier, refFournisseur);
        intervention.retirerPiece(piece);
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

    private static void verifierPiecePresente(Intervention intervention, String numFiche, String refFournisseur) {
        boolean presente = intervention.getUtilisationsPieces().stream()
                .anyMatch(u -> u.getPiece().getRefFournisseur().equals(refFournisseur));
        if (!presente) {
            throw new RessourceIntrouvableException(
                    "La pièce " + refFournisseur + " n'est pas utilisée sur l'intervention " + numFiche);
        }
    }

    private static String exigerRefFournisseur(String refFournisseur) {
        String valeur = normaliser(refFournisseur);
        if (valeur == null) {
            throw new IllegalArgumentException("La référence fournisseur de la pièce est obligatoire (RG42)");
        }
        return valeur;
    }

    private static int exigerQuantite(Integer quantite) {
        if (quantite == null) {
            throw new IllegalArgumentException("La quantité utilisée est obligatoire (RG42)");
        }
        return quantite;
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

    /** Initialise les pièces et taux horaires du salarié dans la transaction pour le calcul des coûts en DTO. */
    private static Intervention preparer(Intervention intervention) {
        intervention.coutPieces();
        intervention.coutMainOeuvreCalculable();
        return intervention;
    }

    private static List<Intervention> preparer(List<Intervention> interventions) {
        interventions.forEach(InterventionService::preparer);
        return interventions;
    }
}
