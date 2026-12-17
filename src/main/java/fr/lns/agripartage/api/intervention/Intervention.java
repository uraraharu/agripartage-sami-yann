package fr.lns.agripartage.api.intervention;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.materiel.Materiel;
import fr.lns.agripartage.api.piece.Piece;
import fr.lns.agripartage.api.salarie.Salarie;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Intervention d'atelier (fiche d'atelier) réalisée par un salarié sur un matériel (RG38 à RG41).
 * <p>
 * Une réparation après casse est obligatoirement rattachée au bon de travail pendant lequel la casse a eu lieu
 * (RG40) et entraîne une franchise à la charge de l'exploitation (RG41). Inversement, un entretien préventif
 * ou une réparation de panne ne comporte ni bon de travail ni franchise.
 */
@Entity
@Table(name = "intervention")
public class Intervention {

    private static final Pattern FORMAT_NUM_FICHE = Pattern.compile("A-\\d{4}-\\d{3}");
    private static final int LONGUEUR_NUM_FICHE = 10;
    private static final int LONGUEUR_MAX_DESCRIPTION = 500;
    private static final int DECIMALES = 2;
    private static final BigDecimal DUREE_MAX = new BigDecimal("999.99");
    private static final BigDecimal FRANCHISE_MAX = new BigDecimal("999999.99");

    @Id
    @Column(name = "num_fiche_atelier", length = LONGUEUR_NUM_FICHE, nullable = false, unique = true,
            updatable = false)
    private String numFicheAtelier;

    @Column(name = "date_intervention", nullable = false)
    private LocalDate dateIntervention;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_intervention", length = 25, nullable = false)
    private TypeIntervention type;

    @Column(name = "duree_intervention_h", nullable = false, precision = 5, scale = DECIMALES)
    private BigDecimal dureeHeures;

    @Column(name = "description_intervention", length = LONGUEUR_MAX_DESCRIPTION)
    private String description;

    /** RG41 : renseigné uniquement lorsque {@link #type} vaut {@link TypeIntervention#REPARATION_CASSE}. */
    @Column(name = "montant_franchise", precision = 8, scale = DECIMALES)
    private BigDecimal montantFranchise;

    /** RG38 : une intervention porte sur un seul matériel. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "num_inventaire", nullable = false, updatable = false)
    private Materiel materiel;

    /** RG38 : une intervention est effectuée par un seul salarié. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricule", nullable = false)
    private Salarie salarie;

    /** RG40 : renseigné uniquement pour une réparation après casse. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "num_bon")
    private BonTravail bonTravail;

    /** RG42 à RG44 : pièces utilisées lors de cette intervention. */
    @OneToMany(mappedBy = "intervention", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<UtilisationPiece> utilisationsPieces = new ArrayList<>();

    /** Constructeur réservé à JPA. */
    protected Intervention() {
    }

    /**
     * Crée une intervention sans bon de travail ni franchise (entretien préventif ou réparation de panne).
     *
     * @throws IllegalArgumentException si une donnée obligatoire ou le type est invalide (ex. casse sans bon)
     */
    public Intervention(String numFicheAtelier, Materiel materiel, Salarie salarie,
                        LocalDate dateIntervention, TypeIntervention type, BigDecimal dureeHeures) {
        this(numFicheAtelier, materiel, salarie, dateIntervention, type, dureeHeures, null, null);
    }

    /**
     * Crée une intervention d'atelier complète (tous types, y compris réparation après casse).
     *
     * @throws IllegalArgumentException si une donnée obligatoire, la durée, la franchise ou la cohérence
     *                                  casse / bon de travail / franchise est invalide (RG38 à RG41)
     */
    public Intervention(String numFicheAtelier, Materiel materiel, Salarie salarie,
                        LocalDate dateIntervention, TypeIntervention type, BigDecimal dureeHeures,
                        BonTravail bonTravail, BigDecimal montantFranchise) {
        String numeroValide = validerNumFiche(numFicheAtelier);
        Materiel materielValide = validerMateriel(materiel);
        Salarie salarieValide = validerSalarie(salarie);
        LocalDate dateValidee = validerDate(dateIntervention);
        TypeIntervention typeValide = validerType(type);
        BigDecimal dureeValidee = validerDuree(dureeHeures);
        BigDecimal franchiseValidee = validerCasseEtFranchise(
                materielValide, typeValide, bonTravail, montantFranchise);
        verifierBonNonFacture(bonTravail);

        this.numFicheAtelier = numeroValide;
        this.materiel = materielValide;
        this.salarie = salarieValide;
        this.dateIntervention = dateValidee;
        this.type = typeValide;
        this.dureeHeures = dureeValidee;
        this.bonTravail = bonTravail;
        this.montantFranchise = franchiseValidee;
        materielValide.ajouterIntervention(this);
        if (bonTravail != null) {
            bonTravail.ajouterIntervention(this);
        }
    }

    // ---------- Validation ----------

    /**
     * RG47 : la franchise d'une casse va sur la facture du bon ; si ce bon est déjà facturé, l'ajouter ou la
     * retirer changerait le total d'une facture émise.
     */
    private static void verifierBonNonFacture(BonTravail bon) {
        if (bon != null && bon.estFacture()) {
            throw new IllegalStateException("Le bon de travail " + bon.getNumBon()
                    + " est déjà facturé : la franchise de casse ne peut plus être ajoutée, modifiée ou retirée (RG47)");
        }
    }

    private static String validerNumFiche(String numFiche) {
        if (numFiche == null || !FORMAT_NUM_FICHE.matcher(numFiche).matches()) {
            throw new IllegalArgumentException(
                    "Le numéro de fiche d'atelier doit respecter le format A-AAAA-NNN (ex. A-2026-087) : "
                            + numFiche);
        }
        return numFiche;
    }

    private static Materiel validerMateriel(Materiel materiel) {
        if (materiel == null) {
            throw new IllegalArgumentException("Le matériel de l'intervention est obligatoire (RG38)");
        }
        return materiel;
    }

    private static Salarie validerSalarie(Salarie salarie) {
        if (salarie == null) {
            throw new IllegalArgumentException("Le salarié intervenant est obligatoire (RG38)");
        }
        return salarie;
    }

    private static LocalDate validerDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("La date d'intervention est obligatoire");
        }
        return date;
    }

    private static TypeIntervention validerType(TypeIntervention type) {
        if (type == null) {
            throw new IllegalArgumentException("Le type d'intervention est obligatoire (RG39)");
        }
        return type;
    }

    private static BigDecimal validerDuree(BigDecimal duree) {
        if (duree == null) {
            throw new IllegalArgumentException("La durée de l'intervention est obligatoire");
        }
        if (duree.signum() <= 0) {
            throw new IllegalArgumentException("La durée de l'intervention doit être strictement positive");
        }
        return verifierMontantOuDuree(duree, "La durée de l'intervention", DUREE_MAX);
    }

    private static BigDecimal validerCasseEtFranchise(Materiel materiel, TypeIntervention type,
                                                      BonTravail bonTravail, BigDecimal montantFranchise) {
        if (type != TypeIntervention.REPARATION_CASSE) {
            if (bonTravail != null || montantFranchise != null) {
                throw new IllegalArgumentException(
                        "Le bon de travail et la franchise ne concernent que les réparations après casse (RG40, RG41)");
            }
            return null;
        }
        if (bonTravail == null) {
            throw new IllegalArgumentException(
                    "Une réparation après casse doit être rattachée au bon de travail concerné (RG40)");
        }
        if (!materiel.equals(bonTravail.getMateriel())) {
            throw new IllegalArgumentException("Le bon de travail " + bonTravail.getNumBon()
                    + " porte sur un autre matériel que l'intervention (RG40)");
        }
        if (montantFranchise == null) {
            throw new IllegalArgumentException(
                    "Une réparation après casse entraîne une franchise obligatoire (RG41)");
        }
        if (montantFranchise.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Le montant de la franchise doit être strictement positif (RG41)");
        }
        return verifierMontantOuDuree(montantFranchise, "Le montant de la franchise", FRANCHISE_MAX);
    }

    private static BigDecimal verifierMontantOuDuree(BigDecimal valeur, String libelle, BigDecimal max) {
        if (valeur.stripTrailingZeros().scale() > DECIMALES) {
            throw new IllegalArgumentException(
                    libelle + " ne doit pas comporter plus de " + DECIMALES + " décimales");
        }
        if (valeur.compareTo(max) > 0) {
            throw new IllegalArgumentException(libelle + " ne doit pas dépasser " + max);
        }
        return valeur.setScale(DECIMALES);
    }

    private static String normaliserDescription(String texte) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        String valeur = texte.strip();
        if (valeur.length() > LONGUEUR_MAX_DESCRIPTION) {
            throw new IllegalArgumentException(
                    "La description de l'intervention ne doit pas dépasser "
                            + LONGUEUR_MAX_DESCRIPTION + " caractères");
        }
        return valeur;
    }

    // ---------- Accesseurs ----------

    public String getNumFicheAtelier() {
        return numFicheAtelier;
    }

    public LocalDate getDateIntervention() {
        return dateIntervention;
    }

    public TypeIntervention getType() {
        return type;
    }

    public BigDecimal getDureeHeures() {
        return dureeHeures;
    }

    public String getDescription() {
        return description;
    }

    /** Description facultative : null ou blanc efface la valeur. */
    public void setDescription(String description) {
        this.description = normaliserDescription(description);
    }

    public BigDecimal getMontantFranchise() {
        return montantFranchise;
    }

    public Materiel getMateriel() {
        return materiel;
    }

    public Salarie getSalarie() {
        return salarie;
    }

    public BonTravail getBonTravail() {
        return bonTravail;
    }

    // ---------- Pièces utilisées (RG42 à RG44) ----------

    public List<UtilisationPiece> getUtilisationsPieces() {
        return Collections.unmodifiableList(utilisationsPieces);
    }

    /**
     * Enregistre l'utilisation d'une pièce sur l'intervention (RG42 à RG44) :
     * fige le prix unitaire actuel de la pièce et déduit la quantité du stock.
     *
     * @throws IllegalArgumentException si la pièce est nulle ou la quantité ≤ 0
     * @throws IllegalStateException    si la pièce est déjà enregistrée ou le stock est insuffisant
     */
    public UtilisationPiece utiliserPiece(Piece piece, int quantite) {
        if (piece == null) {
            throw new IllegalArgumentException("La pièce est obligatoire (RG42)");
        }
        int quantiteValidee = UtilisationPiece.validerQuantite(quantite);
        if (chercherUtilisation(piece) != null) {
            throw new IllegalStateException("La pièce " + piece.getRefFournisseur()
                    + " est déjà enregistrée sur l'intervention " + numFicheAtelier);
        }
        piece.preleverStock(quantiteValidee);
        UtilisationPiece utilisation = new UtilisationPiece(this, piece, quantiteValidee, piece.getPrixUnitaire());
        utilisationsPieces.add(utilisation);
        return utilisation;
    }

    /**
     * Modifie la quantité utilisée d'une pièce déjà enregistrée et ajuste son stock en conséquence (RG42, RG44).
     * Le prix unitaire figé au jour de l'intervention reste inchangé (RG43).
     */
    public UtilisationPiece modifierQuantitePiece(Piece piece, int nouvelleQuantite) {
        if (piece == null) {
            throw new IllegalArgumentException("La pièce est obligatoire (RG42)");
        }
        int quantiteValidee = UtilisationPiece.validerQuantite(nouvelleQuantite);
        UtilisationPiece utilisation = exigerUtilisation(piece);
        int ecart = quantiteValidee - utilisation.getQuantiteUtilisee();
        if (ecart > 0) {
            piece.preleverStock(ecart);
        } else if (ecart < 0) {
            piece.reapprovisionner(-ecart);
        }
        utilisation.setQuantiteUtilisee(quantiteValidee);
        return utilisation;
    }

    /** Retire une pièce de l'intervention et restitue la quantité prélevée au stock (RG44). */
    public void retirerPiece(Piece piece) {
        if (piece == null) {
            throw new IllegalArgumentException("La pièce est obligatoire (RG42)");
        }
        UtilisationPiece utilisation = exigerUtilisation(piece);
        piece.reapprovisionner(utilisation.getQuantiteUtilisee());
        utilisationsPieces.remove(utilisation);
    }

    /** Restitue au stock toutes les pièces consommées (avant suppression de l'intervention). */
    public void retirerToutesLesPieces() {
        for (UtilisationPiece utilisation : utilisationsPieces) {
            utilisation.getPiece().reapprovisionner(utilisation.getQuantiteUtilisee());
        }
        utilisationsPieces.clear();
    }

    private UtilisationPiece chercherUtilisation(Piece piece) {
        return utilisationsPieces.stream()
                .filter(u -> u.getPiece().equals(piece))
                .findFirst()
                .orElse(null);
    }

    private UtilisationPiece exigerUtilisation(Piece piece) {
        UtilisationPiece utilisation = chercherUtilisation(piece);
        if (utilisation == null) {
            throw new IllegalArgumentException("La pièce " + piece.getRefFournisseur()
                    + " n'est pas utilisée sur l'intervention " + numFicheAtelier);
        }
        return utilisation;
    }

    // ---------- Modification et calcul ----------

    /**
     * Met à jour atomiquement les informations modifiables de l'intervention (le matériel reste figé).
     * En cas d'erreur de validation, l'intervention reste inchangée.
     */
    public void modifier(Salarie salarie, LocalDate dateIntervention, TypeIntervention type,
                         BigDecimal dureeHeures, String description,
                         BonTravail bonTravail, BigDecimal montantFranchise) {
        Salarie salarieValide = validerSalarie(salarie);
        LocalDate dateValidee = validerDate(dateIntervention);
        TypeIntervention typeValide = validerType(type);
        BigDecimal dureeValidee = validerDuree(dureeHeures);
        String descriptionValidee = normaliserDescription(description);
        BigDecimal franchiseValidee = validerCasseEtFranchise(
                materiel, typeValide, bonTravail, montantFranchise);
        boolean changementBon = !Objects.equals(this.bonTravail, bonTravail);
        boolean changementFranchise = !memeMontant(this.montantFranchise, franchiseValidee);
        if (changementBon || changementFranchise) {
            verifierBonNonFacture(this.bonTravail);
            verifierBonNonFacture(bonTravail);
        }

        BonTravail ancienBon = this.bonTravail;
        this.salarie = salarieValide;
        this.dateIntervention = dateValidee;
        this.type = typeValide;
        this.dureeHeures = dureeValidee;
        this.description = descriptionValidee;
        this.bonTravail = bonTravail;
        this.montantFranchise = franchiseValidee;
        if (changementBon) {
            if (ancienBon != null) {
                ancienBon.retirerIntervention(this);
            }
            if (bonTravail != null) {
                bonTravail.ajouterIntervention(this);
            }
        }
    }

    /**
     * Détache l'intervention de son bon (côté bon), avant sa suppression.
     *
     * @throws IllegalStateException si le bon est déjà facturé (RG47)
     */
    public void detacherDuBon() {
        if (bonTravail != null) {
            verifierBonNonFacture(bonTravail);
            bonTravail.retirerIntervention(this);
        }
    }

    private static boolean memeMontant(BigDecimal un, BigDecimal autre) {
        return un == null ? autre == null : autre != null && un.compareTo(autre) == 0;
    }

    /** Coût des pièces consommées lors de l'intervention : Σ (quantité × prix figé). */
    public BigDecimal coutPieces() {
        return utilisationsPieces.stream()
                .map(UtilisationPiece::sousTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(DECIMALES, RoundingMode.HALF_UP);
    }

    /**
     * Coût de main-d'œuvre de l'intervention : durée × taux horaire du salarié pour l'année de l'intervention.
     *
     * @throws IllegalStateException si le salarié n'a pas de taux horaire enregistré pour cette année
     */
    public BigDecimal coutMainOeuvre() {
        BigDecimal taux = salarie.tauxPour(dateIntervention.getYear()).getTauxHoraire();
        return dureeHeures.multiply(taux).setScale(DECIMALES, RoundingMode.HALF_UP);
    }

    /** Vrai si le taux horaire du salarié existe pour l'année de l'intervention. */
    public boolean coutMainOeuvreCalculable() {
        int annee = dateIntervention.getYear();
        return salarie.getTauxHoraires().stream().anyMatch(taux -> taux.getAnnee() == annee);
    }

    /**
     * Coût total de l'intervention (pièces + main-d'œuvre).
     *
     * @throws IllegalStateException si le taux horaire du salarié manque pour cette année
     */
    public BigDecimal coutTotal() {
        return coutPieces().add(coutMainOeuvre());
    }

    // ---------- Identité ----------

    /** Égalité sur le numéro de fiche d'atelier ; l'accesseur reste juste avec un proxy Hibernate. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Intervention autre)) {
            return false;
        }
        return numFicheAtelier != null && numFicheAtelier.equals(autre.getNumFicheAtelier());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(numFicheAtelier);
    }

    @Override
    public String toString() {
        return "Intervention{numFicheAtelier='" + numFicheAtelier
                + "', dateIntervention=" + dateIntervention
                + ", type=" + type + "}";
    }
}
