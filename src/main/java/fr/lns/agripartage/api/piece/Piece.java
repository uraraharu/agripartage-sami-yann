package fr.lns.agripartage.api.piece;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Pièce détachée ou consommable stocké à l'atelier de la CUMA (RG42 à RG44).
 * Identifiée par sa référence fournisseur (ex. {@code 84455012}, {@code GR-400}).
 */
@Entity
@Table(name = "piece")
public class Piece {

    private static final int LONGUEUR_MAX_REF_FOURNISSEUR = 30;
    private static final int LONGUEUR_MAX_LIBELLE = 100;
    private static final int DECIMALES_PRIX = 2;
    private static final BigDecimal PRIX_MAX = new BigDecimal("999999.99");

    @Id
    @Column(name = "ref_fournisseur", length = LONGUEUR_MAX_REF_FOURNISSEUR, nullable = false, unique = true,
            updatable = false)
    private String refFournisseur;

    @Column(name = "libelle_piece", length = LONGUEUR_MAX_LIBELLE, nullable = false)
    private String libelle;

    @Column(name = "prix_unitaire_piece", nullable = false, precision = 8, scale = DECIMALES_PRIX)
    private BigDecimal prixUnitaire;

    /** RG44 : quantité disponible en stock, toujours positive ou nulle. */
    @Column(name = "quantite_stock", nullable = false)
    private int quantiteStock;

    /** Constructeur réservé à JPA. */
    protected Piece() {
    }

    /**
     * Crée une pièce référencée au catalogue de l'atelier.
     *
     * @throws IllegalArgumentException si la référence, le libellé, le prix ou le stock est invalide
     */
    public Piece(String refFournisseur, String libelle, BigDecimal prixUnitaire, int quantiteStock) {
        String refValidee = validerRefFournisseur(refFournisseur);
        String libelleValide = validerLibelle(libelle);
        BigDecimal prixValide = validerPrixUnitaire(prixUnitaire);
        int stockValide = validerQuantiteStock(quantiteStock);
        this.refFournisseur = refValidee;
        this.libelle = libelleValide;
        this.prixUnitaire = prixValide;
        this.quantiteStock = stockValide;
    }

    // ---------- Validation ----------

    private static String validerRefFournisseur(String refFournisseur) {
        if (refFournisseur == null || refFournisseur.isBlank()) {
            throw new IllegalArgumentException("La référence fournisseur est obligatoire");
        }
        String valeur = refFournisseur.strip();
        if (valeur.length() > LONGUEUR_MAX_REF_FOURNISSEUR) {
            throw new IllegalArgumentException(
                    "La référence fournisseur ne doit pas dépasser " + LONGUEUR_MAX_REF_FOURNISSEUR + " caractères");
        }
        return valeur;
    }

    private static String validerLibelle(String libelle) {
        if (libelle == null || libelle.isBlank()) {
            throw new IllegalArgumentException("Le libellé de la pièce est obligatoire");
        }
        String valeur = libelle.strip();
        if (valeur.length() > LONGUEUR_MAX_LIBELLE) {
            throw new IllegalArgumentException(
                    "Le libellé de la pièce ne doit pas dépasser " + LONGUEUR_MAX_LIBELLE + " caractères");
        }
        return valeur;
    }

    private static BigDecimal validerPrixUnitaire(BigDecimal prix) {
        if (prix == null) {
            throw new IllegalArgumentException("Le prix unitaire de la pièce est obligatoire");
        }
        if (prix.signum() < 0) {
            throw new IllegalArgumentException("Le prix unitaire de la pièce ne peut pas être négatif");
        }
        if (prix.stripTrailingZeros().scale() > DECIMALES_PRIX) {
            throw new IllegalArgumentException(
                    "Le prix unitaire de la pièce ne doit pas comporter plus de " + DECIMALES_PRIX + " décimales");
        }
        if (prix.compareTo(PRIX_MAX) > 0) {
            throw new IllegalArgumentException("Le prix unitaire de la pièce ne doit pas dépasser " + PRIX_MAX);
        }
        return prix.setScale(DECIMALES_PRIX);
    }

    private static int validerQuantiteStock(int quantiteStock) {
        if (quantiteStock < 0) {
            throw new IllegalArgumentException("La quantité en stock ne peut pas être négative (RG44)");
        }
        return quantiteStock;
    }

    private static int validerQuantiteMouvement(int quantite, String libelleAction) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité " + libelleAction + " doit être strictement positive");
        }
        return quantite;
    }

    // ---------- Accesseurs ----------

    public String getRefFournisseur() {
        return refFournisseur;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = validerLibelle(libelle);
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public void setPrixUnitaire(BigDecimal prixUnitaire) {
        this.prixUnitaire = validerPrixUnitaire(prixUnitaire);
    }

    public int getQuantiteStock() {
        return quantiteStock;
    }

    public void setQuantiteStock(int quantiteStock) {
        this.quantiteStock = validerQuantiteStock(quantiteStock);
    }

    /** Met à jour atomiquement tous les attributs modifiables : aucune modification en cas d'erreur. */
    public void mettreAJour(String libelle, BigDecimal prixUnitaire, int quantiteStock) {
        String libelleValide = validerLibelle(libelle);
        BigDecimal prixValide = validerPrixUnitaire(prixUnitaire);
        int stockValide = validerQuantiteStock(quantiteStock);
        this.libelle = libelleValide;
        this.prixUnitaire = prixValide;
        this.quantiteStock = stockValide;
    }

    // ---------- Gestion du stock (RG44) ----------

    /**
     * Retire du stock la quantité utilisée lors d'une intervention (RG42, RG44).
     *
     * @throws IllegalArgumentException si la quantité est inférieure ou égale à 0
     * @throws IllegalStateException    si le stock disponible est insuffisant (RG44)
     */
    public void preleverStock(int quantite) {
        int aPrelever = validerQuantiteMouvement(quantite, "prélevée");
        if (aPrelever > quantiteStock) {
            throw new IllegalStateException("Stock insuffisant pour la pièce " + refFournisseur
                    + " : demandé " + aPrelever + ", disponible " + quantiteStock + " (RG44)");
        }
        this.quantiteStock -= aPrelever;
    }

    /**
     * Ajoute au stock une quantité reçue en réapprovisionnement.
     *
     * @throws IllegalArgumentException si la quantité est inférieure ou égale à 0 ou provoque un dépassement
     */
    public void reapprovisionner(int quantite) {
        int aAjouter = validerQuantiteMouvement(quantite, "réapprovisionnée");
        if (aAjouter > Integer.MAX_VALUE - quantiteStock) {
            throw new IllegalArgumentException("La quantité en stock dépasse la capacité maximale");
        }
        this.quantiteStock += aAjouter;
    }

    // ---------- Identité ----------

    /** Égalité sur la référence fournisseur ; l'accesseur reste juste avec un proxy Hibernate. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Piece autre)) {
            return false;
        }
        return refFournisseur != null && refFournisseur.equals(autre.getRefFournisseur());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(refFournisseur);
    }

    @Override
    public String toString() {
        return "Piece{refFournisseur='" + refFournisseur + "', libelle='" + libelle
                + "', prixUnitaire=" + prixUnitaire + ", quantiteStock=" + quantiteStock + "}";
    }
}
