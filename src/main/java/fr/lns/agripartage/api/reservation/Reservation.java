package fr.lns.agripartage.api.reservation;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.materiel.Materiel;
import fr.lns.agripartage.api.personne.Personne;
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
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Réservation d'un matériel de la CUMA par une personne adhérente (RG20 à RG26, RG13).
 */
@Entity
@Table(name = "reservation")
public class Reservation {

    private static final int LONGUEUR_NUM_RESERVATION = 6;
    private static final Pattern FORMAT_NUM_RESERVATION = Pattern.compile("R-\\d{4}");
    private static final BigDecimal MINUTES_PAR_HEURE = BigDecimal.valueOf(60);

    @Id
    @Column(name = "num_reservation", length = LONGUEUR_NUM_RESERVATION, nullable = false, unique = true,
            updatable = false)
    private String numReservation;

    @Column(name = "date_demande", nullable = false, updatable = false)
    private LocalDateTime dateDemande;

    @Column(name = "debut_reservation", nullable = false)
    private LocalDateTime debut;

    @Column(name = "fin_reservation", nullable = false)
    private LocalDateTime fin;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_reservation", length = 15, nullable = false)
    private EtatReservation statut;

    /** RG20 : une réservation porte sur un seul matériel. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "num_inventaire", nullable = false, updatable = false)
    private Materiel materiel;

    /** RG20 : une réservation est faite par une seule personne adhérente. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_personne", nullable = false, updatable = false)
    private Personne demandeur;

    /** RG31 : une réservation donne lieu à 0 à n bons de travail. */
    @OneToMany(mappedBy = "reservation")
    private final List<BonTravail> bons = new ArrayList<>();

    /** Constructeur réservé à JPA. */
    protected Reservation() {
    }

    /**
     * Crée une réservation au statut {@link EtatReservation#DEMANDEE} et l'associe au matériel (RG13, RG20 à RG23).
     *
     * @throws IllegalArgumentException si une donnée obligatoire ou la période est invalide
     * @throws IllegalStateException    si le matériel est réformé (RG13)
     */
    public Reservation(String numReservation, Materiel materiel, Personne demandeur,
                       LocalDateTime dateDemande, LocalDateTime debut, LocalDateTime fin) {
        String numeroValide = validerNumReservation(numReservation);
        Materiel materielValide = validerMateriel(materiel);
        Personne demandeurValide = validerDemandeur(demandeur);
        if (dateDemande == null) {
            throw new IllegalArgumentException("La date de demande est obligatoire");
        }
        validerPeriode(debut, fin);

        this.numReservation = numeroValide;
        this.materiel = materielValide;
        this.demandeur = demandeurValide;
        this.dateDemande = dateDemande;
        this.debut = debut;
        this.fin = fin;
        this.statut = EtatReservation.DEMANDEE;
        materielValide.ajouterReservation(this);
    }

    // ---------- Validation ----------

    private static String validerNumReservation(String numReservation) {
        if (numReservation == null || !FORMAT_NUM_RESERVATION.matcher(numReservation).matches()) {
            throw new IllegalArgumentException(
                    "Le numéro de réservation doit respecter le format R-NNNN (ex. R-0387) : " + numReservation);
        }
        return numReservation;
    }

    private static Materiel validerMateriel(Materiel materiel) {
        if (materiel == null) {
            throw new IllegalArgumentException("Le matériel de la réservation est obligatoire");
        }
        materiel.verifierUtilisable();
        return materiel;
    }

    private static Personne validerDemandeur(Personne demandeur) {
        if (demandeur == null) {
            throw new IllegalArgumentException("Le demandeur de la réservation est obligatoire");
        }
        if (demandeur.getExploitation() == null) {
            throw new IllegalArgumentException(
                    "Le demandeur de la réservation doit être rattaché à une exploitation");
        }
        return demandeur;
    }

    private static void validerPeriode(LocalDateTime debut, LocalDateTime fin) {
        if (debut == null) {
            throw new IllegalArgumentException("La date de début est obligatoire");
        }
        if (fin == null) {
            throw new IllegalArgumentException("La date de fin est obligatoire");
        }
        if (!fin.isAfter(debut)) {
            throw new IllegalArgumentException("La date de fin doit être postérieure à la date de début");
        }
    }

    // ---------- Accesseurs ----------

    public String getNumReservation() {
        return numReservation;
    }

    public LocalDateTime getDateDemande() {
        return dateDemande;
    }

    public LocalDateTime getDebut() {
        return debut;
    }

    public LocalDateTime getFin() {
        return fin;
    }

    public EtatReservation getStatut() {
        return statut;
    }

    public Materiel getMateriel() {
        return materiel;
    }

    public Personne getDemandeur() {
        return demandeur;
    }

    // ---------- Règles métier (RG21, RG23 à RG25) ----------

    /** Durée réservée exprimée en heures, au centième d'heure près. */
    public BigDecimal dureeHeures() {
        long minutes = Duration.between(debut, fin).toMinutes();
        return BigDecimal.valueOf(minutes).divide(MINUTES_PAR_HEURE, 2, RoundingMode.HALF_UP);
    }

    /**
     * Vrai si les deux réservations portent sur le même matériel et ont des périodes [debut, fin[ qui se recouvrent.
     * Une réservation ne se chevauche pas avec elle-même (RG25).
     */
    public boolean chevauche(Reservation autre) {
        if (autre == null || this == autre || this.equals(autre)) {
            return false;
        }
        return materiel.equals(autre.materiel)
                && debut.isBefore(autre.fin)
                && autre.debut.isBefore(fin);
    }

    /**
     * Passe la réservation de « demandée » à « confirmée » (RG23, RG24, RG25).
     *
     * @throws IllegalArgumentException si le confirmateur est nul
     * @throws IllegalStateException    si le confirmateur n'est pas le responsable du matériel, si la réservation
     *                                  n'est pas demandée, si le matériel n'est pas disponible ou si une autre
     *                                  réservation confirmée la chevauche
     */
    public void confirmer(Personne confirmateur) {
        if (confirmateur == null) {
            throw new IllegalArgumentException("La personne qui confirme est obligatoire");
        }
        if (!materiel.estResponsable(confirmateur)) {
            throw new IllegalStateException("Seul le responsable du matériel " + materiel.getNumInventaire()
                    + " peut confirmer cette réservation (RG24)");
        }
        if (statut != EtatReservation.DEMANDEE) {
            throw new IllegalStateException("Seule une réservation demandée peut être confirmée (RG23)");
        }
        if (!materiel.estDisponible()) {
            throw new IllegalStateException(
                    "Le matériel " + materiel.getNumInventaire() + " n'est pas disponible (RG12, RG13)");
        }
        boolean conflit = materiel.getReservations().stream()
                .anyMatch(autre -> autre.statut == EtatReservation.CONFIRMEE && this.chevauche(autre));
        if (conflit) {
            throw new IllegalStateException("Ce créneau chevauche déjà une réservation confirmée sur le matériel "
                    + materiel.getNumInventaire() + " (RG25)");
        }
        this.statut = EtatReservation.CONFIRMEE;
    }

    /**
     * Annule la réservation (RG23, RG26).
     *
     * @throws IllegalStateException si elle est déjà annulée ou si elle a donné lieu à un bon de travail
     */
    public void annuler() {
        if (statut == EtatReservation.ANNULEE) {
            throw new IllegalStateException("La réservation " + numReservation + " est déjà annulée");
        }
        if (!bons.isEmpty()) {
            throw new IllegalStateException("La réservation " + numReservation
                    + " a donné lieu à un bon de travail : elle ne peut plus être annulée (RG26)");
        }
        this.statut = EtatReservation.ANNULEE;
    }

    // ---------- Bons de travail (RG31) ----------

    public List<BonTravail> getBons() {
        return Collections.unmodifiableList(bons);
    }

    /**
     * Associe un bon à cette réservation (maintien de l'association bidirectionnelle). Appelée par
     * {@link BonTravail#rattacherReservation(Reservation)}, qui contrôle la cohérence (RG26, RG32).
     */
    public void ajouterBon(BonTravail bon) {
        if (bon == null) {
            throw new IllegalArgumentException("Le bon de travail est obligatoire");
        }
        if (!this.equals(bon.getReservation())) {
            throw new IllegalArgumentException("Le bon " + bon.getNumBon() + " n'est pas rattaché à cette réservation");
        }
        if (bons.stream().noneMatch(b -> b == bon || b.equals(bon))) {
            bons.add(bon);
        }
    }

    /** Retire un bon de cette réservation. Appelée par {@link BonTravail#detacherReservation()}. */
    public void retirerBon(BonTravail bon) {
        if (bon == null) {
            throw new IllegalArgumentException("Le bon de travail est obligatoire");
        }
        if (this.equals(bon.getReservation())) {
            throw new IllegalArgumentException("Le bon " + bon.getNumBon() + " est encore rattaché à cette réservation");
        }
        bons.removeIf(b -> b == bon || b.equals(bon));
    }

    /** Modifie le créneau d'une réservation encore au statut {@link EtatReservation#DEMANDEE} (RG21). */
    public void modifierPeriode(LocalDateTime debut, LocalDateTime fin) {
        if (statut != EtatReservation.DEMANDEE) {
            throw new IllegalStateException("Seule une réservation demandée peut voir sa période modifiée");
        }
        validerPeriode(debut, fin);
        this.debut = debut;
        this.fin = fin;
    }

    // ---------- Identité ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Reservation autre)) {
            return false;
        }
        return numReservation != null && numReservation.equals(autre.getNumReservation());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(numReservation);
    }

    @Override
    public String toString() {
        return "Reservation{numReservation='" + numReservation + "', debut=" + debut
                + ", fin=" + fin + ", statut=" + statut + "}";
    }
}
