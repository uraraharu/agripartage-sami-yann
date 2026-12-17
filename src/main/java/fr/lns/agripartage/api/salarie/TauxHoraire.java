package fr.lns.agripartage.api.salarie;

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
 * Taux horaire annuel d'un salarié : classe d'association ETRE_PAYE(#matricule, #annee, taux_horaire).
 * RG36 : un salarié a un taux horaire de facturation, historisé par année.
 * <p>
 * Un taux horaire est créé uniquement par {@link Salarie#ajouterTauxHoraire(int, BigDecimal)}, qui maintient
 * l'association des deux côtés. Le salarié et l'année forment l'identifiant : ils ne changent jamais.
 */
@Entity
@Table(name = "taux_horaire")
@IdClass(TauxHoraire.Identifiant.class)
public class TauxHoraire {

    static final int ANNEE_MIN = 1900;
    static final int ANNEE_MAX = 9999;
    private static final int DECIMALES_TAUX = 2;
    private static final BigDecimal TAUX_MAX = new BigDecimal("9999.99");

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricule", nullable = false, updatable = false)
    private Salarie salarie;

    @Id
    @Column(name = "annee", nullable = false, updatable = false)
    private Integer annee;

    @Column(name = "taux_horaire", nullable = false, precision = 6, scale = DECIMALES_TAUX)
    private BigDecimal tauxHoraire;

    /** Constructeur réservé à JPA. */
    protected TauxHoraire() {
    }

    /** Réservé à {@link Salarie#ajouterTauxHoraire(int, BigDecimal)}, qui ajoute le taux au salarié. */
    TauxHoraire(Salarie salarie, int annee, BigDecimal tauxHoraire) {
        if (salarie == null) {
            throw new IllegalArgumentException("Le salarié du taux horaire est obligatoire");
        }
        BigDecimal taux = validerTaux(tauxHoraire);
        this.annee = validerAnnee(annee);
        this.salarie = salarie;
        this.tauxHoraire = taux;
    }

    // ---------- Accesseurs ----------

    public Salarie getSalarie() {
        return salarie;
    }

    public int getAnnee() {
        return annee;
    }

    /** Taux horaire HT de facturation du salarié (RG36). */
    public BigDecimal getTauxHoraire() {
        return tauxHoraire;
    }

    /** Corrige le taux horaire de cette année (le salarié et l'année restent inchangés). */
    public void setTauxHoraire(BigDecimal tauxHoraire) {
        this.tauxHoraire = validerTaux(tauxHoraire);
    }

    // ---------- Validation ----------

    static int validerAnnee(int annee) {
        if (annee < ANNEE_MIN || annee > ANNEE_MAX) {
            throw new IllegalArgumentException(
                    "L'année du taux horaire doit être comprise entre " + ANNEE_MIN + " et " + ANNEE_MAX + " : " + annee);
        }
        return annee;
    }

    private static BigDecimal validerTaux(BigDecimal taux) {
        if (taux == null) {
            throw new IllegalArgumentException("Le taux horaire est obligatoire");
        }
        if (taux.signum() <= 0) {
            throw new IllegalArgumentException("Le taux horaire doit être strictement positif");
        }
        if (taux.stripTrailingZeros().scale() > DECIMALES_TAUX) {
            throw new IllegalArgumentException(
                    "Le taux horaire ne doit pas comporter plus de " + DECIMALES_TAUX + " décimales");
        }
        if (taux.compareTo(TAUX_MAX) > 0) {
            throw new IllegalArgumentException("Le taux horaire ne doit pas dépasser " + TAUX_MAX);
        }
        return taux.setScale(DECIMALES_TAUX);
    }

    // ---------- Identité ----------

    /** Égalité sur l'identifiant (salarié, année) ; le salarié est comparé sur son propre matricule. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TauxHoraire autre)) {
            return false;
        }
        return salarie != null && salarie.equals(autre.salarie) && Objects.equals(annee, autre.annee);
    }

    @Override
    public int hashCode() {
        return Objects.hash(TauxHoraire.class, annee);
    }

    @Override
    public String toString() {
        return "TauxHoraire{annee=" + annee + ", tauxHoraire=" + tauxHoraire + "}";
    }

    /** Identifiant composé du taux horaire : matricule du salarié et année. */
    public static class Identifiant implements Serializable {

        private String salarie;
        private Integer annee;

        /** Constructeur réservé à JPA. */
        protected Identifiant() {
        }

        public Identifiant(String salarie, Integer annee) {
            this.salarie = salarie;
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
            return Objects.equals(salarie, autre.salarie) && Objects.equals(annee, autre.annee);
        }

        @Override
        public int hashCode() {
            return Objects.hash(salarie, annee);
        }
    }
}
