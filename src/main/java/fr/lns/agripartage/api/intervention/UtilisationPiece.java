package fr.lns.agripartage.api.intervention;

import fr.lns.agripartage.api.piece.Piece;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Pièce utilisée lors d'une intervention d'atelier : classe d'association
 * {@code UTILISER(#num_fiche_atelier, #ref_fournisseur, quantite_utilisee, prix_unitaire_applique)}.
 * <p>
 * RG42 : quantité utilisée strictement positive.
 * RG43 : le prix unitaire appliqué est copié depuis le catalogue et figé au jour de l'intervention.
 * RG44 : le prélèvement baisse le stock de la pièce sans jamais le rendre négatif.
 */
@Entity
@Table(name = "utilisation_piece")
@IdClass(UtilisationPiece.Identifiant.class)
public class UtilisationPiece {

    private static final int DECIMALES = 2;
    private static final BigDecimal PRIX_MAX = new BigDecimal("999999.99");

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "num_fiche_atelier", nullable = false, updatable = false)
    private Intervention intervention;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ref_fournisseur", nullable = false, updatable = false)
    private Piece piece;

    @Column(name = "quantite_utilisee", nullable = false)
    private int quantiteUtilisee;

    /** RG43 : prix unitaire HT figé au moment de l'intervention. */
    @Column(name = "prix_unitaire_applique", nullable = false, precision = 8, scale = DECIMALES, updatable = false)
    private BigDecimal prixUnitaireApplique;

    /** Constructeur réservé à JPA. */
    protected UtilisationPiece() {
    }

    /** Réservé à {@link Intervention#utiliserPiece(Piece, int)}. */
    UtilisationPiece(Intervention intervention, Piece piece, int quantiteUtilisee, BigDecimal prixUnitaireApplique) {
        if (intervention == null) {
            throw new IllegalArgumentException("L'intervention est obligatoire");
        }
        if (piece == null) {
            throw new IllegalArgumentException("La pièce est obligatoire (RG42)");
        }
        int quantite = validerQuantite(quantiteUtilisee);
        BigDecimal prix = validerPrix(prixUnitaireApplique);

        this.intervention = intervention;
        this.piece = piece;
        this.quantiteUtilisee = quantite;
        this.prixUnitaireApplique = prix;
    }

    // ---------- Validation ----------

    static int validerQuantite(int quantite) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité utilisée doit être strictement positive (RG42)");
        }
        return quantite;
    }

    private static BigDecimal validerPrix(BigDecimal prix) {
        if (prix == null) {
            throw new IllegalArgumentException("Le prix unitaire appliqué est obligatoire (RG43)");
        }
        if (prix.signum() < 0) {
            throw new IllegalArgumentException("Le prix unitaire appliqué ne peut pas être négatif");
        }
        if (prix.stripTrailingZeros().scale() > DECIMALES) {
            throw new IllegalArgumentException(
                    "Le prix unitaire appliqué ne doit pas comporter plus de " + DECIMALES + " décimales");
        }
        if (prix.compareTo(PRIX_MAX) > 0) {
            throw new IllegalArgumentException("Le prix unitaire appliqué ne doit pas dépasser " + PRIX_MAX);
        }
        return prix.setScale(DECIMALES);
    }

    // ---------- Accesseurs et calcul ----------

    public Intervention getIntervention() {
        return intervention;
    }

    public Piece getPiece() {
        return piece;
    }

    public int getQuantiteUtilisee() {
        return quantiteUtilisee;
    }

    void setQuantiteUtilisee(int quantiteUtilisee) {
        this.quantiteUtilisee = validerQuantite(quantiteUtilisee);
    }

    public BigDecimal getPrixUnitaireApplique() {
        return prixUnitaireApplique;
    }

    /** Coût de cette ligne de pièce (quantité utilisée × prix figé), au centime. */
    public BigDecimal sousTotal() {
        return prixUnitaireApplique.multiply(BigDecimal.valueOf(quantiteUtilisee))
                .setScale(DECIMALES, RoundingMode.HALF_UP);
    }

    // ---------- Identité ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof UtilisationPiece autre)) {
            return false;
        }
        return intervention != null && intervention.equals(autre.intervention)
                && piece != null && piece.equals(autre.piece);
    }

    @Override
    public int hashCode() {
        return Objects.hash(intervention, piece);
    }

    @Override
    public String toString() {
        return "UtilisationPiece{quantiteUtilisee=" + quantiteUtilisee
                + ", prixUnitaireApplique=" + prixUnitaireApplique + "}";
    }

    /** Identifiant composé : numéro de fiche d'atelier et référence fournisseur de la pièce. */
    public static class Identifiant implements Serializable {

        private String intervention;
        private String piece;

        /** Constructeur réservé à JPA. */
        protected Identifiant() {
        }

        public Identifiant(String intervention, String piece) {
            this.intervention = intervention;
            this.piece = piece;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Identifiant autre)) {
                return false;
            }
            return Objects.equals(intervention, autre.intervention) && Objects.equals(piece, autre.piece);
        }

        @Override
        public int hashCode() {
            return Objects.hash(intervention, piece);
        }
    }
}
