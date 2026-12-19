package fr.lns.agripartage.api.facture;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.exploitation.Exploitation;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Facture mensuelle d'une exploitation : elle regroupe les bons de travail du mois et les franchises de casse
 * qui s'y rattachent (RG45 à RG52).
 * <p>
 * Le statut n'est pas stocké : il se déduit de la date de paiement et de l'échéance (RG50), voir
 * {@link #statutAu(LocalDate)}.
 */
@Entity
@Table(name = "facture", uniqueConstraints = @UniqueConstraint(
        name = "uk_facture_exploitation_mois", columnNames = {"siret", "mois_facture"}))
public class Facture {

    private static final Pattern FORMAT_NUM_FACTURE = Pattern.compile("(\\d{4})-(\\d{4})");
    private static final int LONGUEUR_NUM_FACTURE = 9;
    private static final String NUMERO_ANNUEL_INTERDIT = "0000";
    private static final int NUMERO_ANNUEL_MAX = 9999;
    private static final String FORMAT_NUMERO = "%04d-%04d";
    /** RG51 : taux de TVA en pourcentage, enregistré sur la facture pour pouvoir la recalculer plus tard. */
    static final BigDecimal TAUX_TVA = new BigDecimal("20.00");
    private static final BigDecimal CENT = new BigDecimal("100");
    private static final int DELAI_PAIEMENT_JOURS = 30;
    private static final int DECIMALES_MONTANT = 2;

    @Id
    @Column(name = "num_facture", length = LONGUEUR_NUM_FACTURE, nullable = false, unique = true, updatable = false)
    private String numFacture;

    @Column(name = "date_emission", nullable = false, updatable = false)
    private LocalDate dateEmission;

    @Convert(converter = ConvertisseurMois.class)
    @Column(name = "mois_facture", length = 7, nullable = false, updatable = false)
    private YearMonth moisFacture;

    @Column(name = "taux_tva", precision = 4, scale = 2, nullable = false, updatable = false)
    private BigDecimal tauxTva;

    /** RG52 : null tant que la facture n'est pas payée. */
    @Column(name = "date_paiement")
    private LocalDate datePaiement;

    /** RG45 : une facture par exploitation et par mois. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "siret", nullable = false, updatable = false)
    private Exploitation exploitation;

    /** RG45, RG46 : bons du mois facturés sur cette facture. */
    @OneToMany(mappedBy = "facture")
    private final List<BonTravail> bons = new ArrayList<>();

    /** Constructeur réservé à JPA. */
    protected Facture() {
    }

    /**
     * Crée une facture émise, sans bon, au taux de TVA en vigueur (RG48, RG51).
     *
     * @throws IllegalArgumentException si le numéro n'a pas le format AAAA-NNNN, si son année n'est pas celle de
     *                                  l'émission, si une donnée obligatoire manque ou si la facture est émise
     *                                  avant la fin du mois facturé
     */
    public Facture(String numFacture, Exploitation exploitation, YearMonth moisFacture, LocalDate dateEmission) {
        if (exploitation == null) {
            throw new IllegalArgumentException("L'exploitation facturée est obligatoire (RG45)");
        }
        if (moisFacture == null) {
            throw new IllegalArgumentException("Le mois facturé est obligatoire (RG45)");
        }
        if (dateEmission == null) {
            throw new IllegalArgumentException("La date d'émission est obligatoire");
        }
        String numero = validerNumFacture(numFacture, dateEmission);
        verifierEmissionApresLeMois(moisFacture, dateEmission);

        this.numFacture = numero;
        this.exploitation = exploitation;
        this.moisFacture = moisFacture;
        this.dateEmission = dateEmission;
        this.tauxTva = TAUX_TVA;
    }

    // ---------- Numérotation (RG48) ----------

    /**
     * Numéro de la prochaine facture émise une année donnée : 0001 pour la première facture de l'année, puis le
     * dernier numéro de cette année plus un (RG48 : numérotation remise à 0001 chaque année).
     *
     * @param annee                  année d'émission
     * @param dernierNumeroDeLAnnee  plus grand numéro déjà attribué cette année, ou null s'il n'y en a pas
     * @throws IllegalArgumentException si le dernier numéro n'a pas le format AAAA-NNNN ou n'est pas de cette année
     * @throws IllegalStateException    si les 9999 numéros de l'année sont épuisés
     */
    public static String numeroSuivant(int annee, String dernierNumeroDeLAnnee) {
        if (dernierNumeroDeLAnnee == null) {
            return String.format(FORMAT_NUMERO, annee, 1);
        }
        Matcher correspondance = FORMAT_NUM_FACTURE.matcher(dernierNumeroDeLAnnee);
        if (!correspondance.matches() || Integer.parseInt(correspondance.group(1)) != annee) {
            throw new IllegalArgumentException(
                    "Le dernier numéro " + dernierNumeroDeLAnnee + " n'est pas un numéro de facture de " + annee);
        }
        int dernier = Integer.parseInt(correspondance.group(2));
        if (dernier >= NUMERO_ANNUEL_MAX) {
            throw new IllegalStateException(
                    "Les numéros de facture de " + annee + " sont épuisés (" + dernierNumeroDeLAnnee + ")");
        }
        return String.format(FORMAT_NUMERO, annee, dernier + 1);
    }

    // ---------- Validation ----------

    /** RG48 : format AAAA-NNNN, AAAA = année d'émission, numéro annuel à partir de 0001. */
    private static String validerNumFacture(String numFacture, LocalDate dateEmission) {
        if (numFacture == null || !FORMAT_NUM_FACTURE.matcher(numFacture).matches()) {
            throw new IllegalArgumentException(
                    "Le numéro de facture doit respecter le format AAAA-NNNN (ex. 2026-0214) : " + numFacture);
        }
        String annee = numFacture.substring(0, 4);
        String numeroAnnuel = numFacture.substring(5);
        if (NUMERO_ANNUEL_INTERDIT.equals(numeroAnnuel)) {
            throw new IllegalArgumentException(
                    "La numérotation des factures commence à 0001 chaque année (RG48) : " + numFacture);
        }
        if (Integer.parseInt(annee) != dateEmission.getYear()) {
            throw new IllegalArgumentException("L'année du numéro de facture " + numFacture
                    + " doit être celle de l'émission (" + dateEmission.getYear() + ") (RG48)");
        }
        return numFacture;
    }

    /** RG45 : la facture regroupe tous les bons du mois, elle ne peut donc être émise qu'une fois le mois terminé. */
    private static void verifierEmissionApresLeMois(YearMonth mois, LocalDate dateEmission) {
        LocalDate premierJourPossible = mois.plusMonths(1).atDay(1);
        if (dateEmission.isBefore(premierJourPossible)) {
            throw new IllegalArgumentException("La facture du mois " + mois
                    + " ne peut être émise qu'après la fin du mois, à partir du " + premierJourPossible);
        }
    }

    private void verifierNonPayee() {
        if (estPayee()) {
            throw new IllegalStateException("La facture " + numFacture + " est payée : elle ne peut plus être modifiée");
        }
    }

    // ---------- Accesseurs ----------

    public String getNumFacture() {
        return numFacture;
    }

    public LocalDate getDateEmission() {
        return dateEmission;
    }

    public YearMonth getMoisFacture() {
        return moisFacture;
    }

    /** Taux de TVA en pourcentage (20.00 pour 20 %). */
    public BigDecimal getTauxTva() {
        return tauxTva;
    }

    public Exploitation getExploitation() {
        return exploitation;
    }

    public LocalDate getDatePaiement() {
        return datePaiement;
    }

    // ---------- Bons (RG45, RG46) ----------

    public List<BonTravail> getBons() {
        return Collections.unmodifiableList(bons);
    }

    /**
     * Ajoute un bon de travail à la facture et maintient l'association des deux côtés.
     *
     * @throws IllegalArgumentException si le bon est absent, appartient à une autre exploitation ou à un autre mois
     *                                  (RG45)
     * @throws IllegalStateException    si le bon est déjà facturé (RG46), si son montant ne peut pas être calculé
     *                                  ou si la facture est payée
     */
    public void ajouterBon(BonTravail bon) {
        if (bon == null) {
            throw new IllegalArgumentException("Le bon de travail est obligatoire");
        }
        verifierNonPayee();
        if (bon.estFacture()) {
            throw new IllegalStateException("Le bon " + bon.getNumBon() + " est déjà facturé (facture "
                    + bon.getFacture().getNumFacture() + ") : un bon n'est facturé qu'une seule fois (RG46)");
        }
        if (!Objects.equals(exploitation.getSiret(), bon.getExploitation().getSiret())) {
            throw new IllegalArgumentException("Le bon " + bon.getNumBon()
                    + " appartient à une autre exploitation que celle de la facture (RG45)");
        }
        if (!YearMonth.from(bon.getDateBon()).equals(moisFacture)) {
            throw new IllegalArgumentException("Le bon " + bon.getNumBon() + " du " + bon.getDateBon()
                    + " n'est pas du mois facturé " + moisFacture + " (RG45)");
        }
        if (!bon.montantCalculable()) {
            throw new IllegalStateException("Le montant du bon " + bon.getNumBon() + " ne peut pas être calculé :"
                    + " tarif de la catégorie ou taux du chauffeur manquant pour " + bon.getDateBon().getYear());
        }
        bons.add(bon);
        bon.affecterFacture(this);
    }

    /**
     * Retire tous les bons de la facture (des deux côtés), avant sa suppression.
     *
     * @throws IllegalStateException si la facture est payée
     */
    void libererBons() {
        verifierNonPayee();
        List<BonTravail> liberes = List.copyOf(bons);
        bons.clear();
        liberes.forEach(BonTravail::retirerFacture);
    }

    // ---------- Montants (RG47, RG51) ----------

    /** Somme des montants HT des bons de la facture. */
    public BigDecimal totalBonsHT() {
        return somme(BonTravail::montantHT);
    }

    /** RG47 : somme des franchises de casse rattachées aux bons de la facture. */
    public BigDecimal totalFranchises() {
        return somme(BonTravail::montantFranchises);
    }

    /** Total HT = bons + franchises. */
    public BigDecimal totalHT() {
        return totalBonsHT().add(totalFranchises());
    }

    /** TVA = total HT × taux / 100, arrondie au centime (HALF_UP). */
    public BigDecimal montantTva() {
        return totalHT().multiply(tauxTva).divide(CENT, DECIMALES_MONTANT, RoundingMode.HALF_UP);
    }

    /** RG51 : total TTC = total HT + TVA. */
    public BigDecimal totalTTC() {
        return totalHT().add(montantTva());
    }

    private BigDecimal somme(Function<BonTravail, BigDecimal> montant) {
        return bons.stream().map(montant).reduce(BigDecimal.ZERO.setScale(DECIMALES_MONTANT), BigDecimal::add);
    }

    // ---------- Échéance et paiement (RG49, RG50, RG52) ----------

    /** RG49 : échéance = date d'émission + 30 jours. */
    public LocalDate dateEcheance() {
        return dateEmission.plusDays(DELAI_PAIEMENT_JOURS);
    }

    public boolean estPayee() {
        return datePaiement != null;
    }

    /**
     * RG50 : payée si un paiement est enregistré ; sinon en retard après l'échéance, émise jusqu'à l'échéance
     * incluse.
     *
     * @throws IllegalArgumentException si la date de référence est absente
     */
    public StatutFacture statutAu(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("La date de référence du statut est obligatoire");
        }
        if (estPayee()) {
            return StatutFacture.PAYEE;
        }
        return date.isAfter(dateEcheance()) ? StatutFacture.EN_RETARD : StatutFacture.EMISE;
    }

    /**
     * RG52 : enregistre le paiement de la facture.
     *
     * @throws IllegalArgumentException si la date est absente ou antérieure à l'émission
     * @throws IllegalStateException    si la facture est déjà payée
     */
    public void enregistrerPaiement(LocalDate date) {
        verifierNonPayee();
        if (date == null) {
            throw new IllegalArgumentException("La date de paiement est obligatoire (RG52)");
        }
        if (date.isBefore(dateEmission)) {
            throw new IllegalArgumentException("La date de paiement (" + date
                    + ") ne peut pas précéder la date d'émission (" + dateEmission + ")");
        }
        this.datePaiement = date;
    }

    // ---------- Identité ----------

    /** Égalité sur le numéro de facture ; l'accesseur est utilisé pour rester juste avec un proxy Hibernate. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Facture autre)) {
            return false;
        }
        return numFacture != null && numFacture.equals(autre.getNumFacture());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(numFacture);
    }

    @Override
    public String toString() {
        return "Facture{numFacture='" + numFacture + "', moisFacture=" + moisFacture
                + ", dateEmission=" + dateEmission + "}";
    }
}
