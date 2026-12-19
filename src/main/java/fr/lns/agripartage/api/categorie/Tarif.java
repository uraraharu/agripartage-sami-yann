package fr.lns.agripartage.api.categorie;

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
import java.util.Objects;

/**
 * Tarif annuel d'une catégorie : classe d'association TARIFER(#id_categorie, #annee, prix_unitaire_tarif).
 * RG16 : le tarif dépend de la catégorie, pas du matériel.
 * RG18 : un tarif par catégorie et par année. RG19 : les anciens tarifs sont conservés.
 * <p>
 * Un tarif est créé uniquement par {@link Categorie#ajouterTarif(int, BigDecimal)}, qui maintient l'association
 * des deux côtés. La catégorie et l'année forment l'identifiant : elles ne changent jamais.
 */
@Entity
@Table(name = "tarif")
@IdClass(Tarif.Identifiant.class)
public class Tarif {

    static final int ANNEE_MIN = 1900;
    static final int ANNEE_MAX = 9999;
    private static final int DECIMALES_PRIX = 2;
    private static final BigDecimal PRIX_MAX = new BigDecimal("999999.99");

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_categorie", nullable = false, updatable = false)
    private Categorie categorie;

    @Id
    @Column(name = "annee_tarif", nullable = false, updatable = false)
    private Integer annee;

    @Column(name = "prix_unitaire_tarif", nullable = false, precision = 8, scale = DECIMALES_PRIX)
    private BigDecimal prixUnitaire;

    /** Constructeur réservé à JPA. */
    protected Tarif() {
    }

    /** Réservé à {@link Categorie#ajouterTarif(int, BigDecimal)}, qui ajoute le tarif à la catégorie. */
    Tarif(Categorie categorie, int annee, BigDecimal prixUnitaire) {
        if (categorie == null) {
            throw new IllegalArgumentException("La catégorie du tarif est obligatoire");
        }
        BigDecimal prix = validerPrix(prixUnitaire);
        this.annee = validerAnnee(annee);
        this.categorie = categorie;
        this.prixUnitaire = prix;
    }

    // ---------- Accesseurs ----------

    public Categorie getCategorie() {
        return categorie;
    }

    public int getAnnee() {
        return annee;
    }

    /** Prix HT par unité de facturation de la catégorie (RG17). */
    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    /** Corrige le prix voté pour cette année (la catégorie et l'année restent inchangées). */
    public void setPrixUnitaire(BigDecimal prixUnitaire) {
        this.prixUnitaire = validerPrix(prixUnitaire);
    }

    // ---------- Validation ----------

    static int validerAnnee(int annee) {
        if (annee < ANNEE_MIN || annee > ANNEE_MAX) {
            throw new IllegalArgumentException(
                    "L'année du tarif doit être comprise entre " + ANNEE_MIN + " et " + ANNEE_MAX + " : " + annee);
        }
        return annee;
    }

    private static BigDecimal validerPrix(BigDecimal prix) {
        if (prix == null) {
            throw new IllegalArgumentException("Le prix unitaire du tarif est obligatoire");
        }
        if (prix.signum() <= 0) {
            throw new IllegalArgumentException("Le prix unitaire du tarif doit être strictement positif");
        }
        if (prix.stripTrailingZeros().scale() > DECIMALES_PRIX) {
            throw new IllegalArgumentException(
                    "Le prix unitaire du tarif ne doit pas comporter plus de " + DECIMALES_PRIX + " décimales");
        }
        if (prix.compareTo(PRIX_MAX) > 0) {
            throw new IllegalArgumentException("Le prix unitaire du tarif ne doit pas dépasser " + PRIX_MAX);
        }
        return prix.setScale(DECIMALES_PRIX);
    }

    // ---------- Identité ----------

    /** Égalité sur l'identifiant (catégorie, année) ; la catégorie est comparée sur son propre identifiant. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Tarif autre)) {
            return false;
        }
        return categorie != null && categorie.equals(autre.categorie) && Objects.equals(annee, autre.annee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(Tarif.class, annee);
    }

    @Override
    public String toString() {
        return "Tarif{annee=" + annee + ", prixUnitaire=" + prixUnitaire + "}";
    }

    /** Identifiant composé du tarif : identifiant de la catégorie et année. */
    public static class Identifiant implements Serializable {

        private Integer categorie;
        private Integer annee;

        /** Constructeur réservé à JPA. */
        protected Identifiant() {
        }

        public Identifiant(Integer categorie, Integer annee) {
            this.categorie = categorie;
            this.annee = annee;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Identifiant autre)) {
                return false;
            }
            return Objects.equals(categorie, autre.categorie) && Objects.equals(annee, autre.annee);
        }

        @Override
        public int hashCode() {
            return Objects.hash(categorie, annee);
        }
    }
}
