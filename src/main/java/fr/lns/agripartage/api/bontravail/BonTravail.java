package fr.lns.agripartage.api.bontravail;

import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.facture.Facture;
import fr.lns.agripartage.api.intervention.Intervention;
import fr.lns.agripartage.api.materiel.Materiel;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.reservation.EtatReservation;
import fr.lns.agripartage.api.reservation.Reservation;
import fr.lns.agripartage.api.salarie.Salarie;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * Bon de travail : utilisation réelle d'un matériel par une exploitation, base de la facturation (RG27 à RG35, RG37).
 * <p>
 * Le bon est rempli par une personne adhérente ; l'exploitation facturée est celle de cette personne (RG28).
 * Il peut découler d'une réservation confirmée (RG31, RG32) et faire appel à un chauffeur salarié (RG33, RG37).
 */
@Entity
@Table(name = "bon_travail")
public class BonTravail {

    private static final Pattern FORMAT_NUM_BON = Pattern.compile("\\d{4}");
    private static final int LONGUEUR_NUM_BON = 4;
    private static final int LONGUEUR_MAX_COMMUNE = 60;
    private static final int LONGUEUR_MAX_OBSERVATIONS = 500;
    private static final int DECIMALES_QUANTITE = 2;
    private static final BigDecimal QUANTITE_MAX = new BigDecimal("999999.99");
    private static final int DECIMALES_COMPTEUR = 1;
    private static final BigDecimal COMPTEUR_MAX = new BigDecimal("9999999.9");
    private static final int DECIMALES_HEURES_CHAUFFEUR = 2;
    private static final BigDecimal HEURES_CHAUFFEUR_MAX = new BigDecimal("999.99");
    private static final int DECIMALES_MONTANT = 2;

    @Id
    @Column(name = "num_bon", length = LONGUEUR_NUM_BON, nullable = false, unique = true, updatable = false)
    private String numBon;

    @Column(name = "date_bon", nullable = false)
    private LocalDate dateBon;

    /** RG29 : dans l'unité de facturation de la catégorie du matériel (heure, hectare ou jour). */
    @Column(name = "quantite_realisee", nullable = false, precision = 8, scale = DECIMALES_QUANTITE)
    private BigDecimal quantiteRealisee;

    @Column(name = "commune_travail", length = LONGUEUR_MAX_COMMUNE)
    private String communeTravail;

    @Column(name = "observations", length = LONGUEUR_MAX_OBSERVATIONS)
    private String observations;

    /** RG30 : automoteur uniquement. */
    @Column(name = "compteur_depart", precision = 8, scale = DECIMALES_COMPTEUR)
    private BigDecimal compteurDepart;

    /** RG30 : automoteur uniquement, supérieur ou égal au compteur de départ. */
    @Column(name = "compteur_retour", precision = 8, scale = DECIMALES_COMPTEUR)
    private BigDecimal compteurRetour;

    /** RG33 : renseignées si et seulement si un chauffeur est affecté. */
    @Column(name = "heures_chauffeur", precision = 5, scale = DECIMALES_HEURES_CHAUFFEUR)
    private BigDecimal heuresChauffeur;

    /** RG28 : un bon concerne un seul matériel. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "num_inventaire", nullable = false, updatable = false)
    private Materiel materiel;

    /** RG28 : rempli par une personne de l'exploitation facturée. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_personne", nullable = false, updatable = false)
    private Personne redacteur;

    /** RG31 : 0 ou 1 réservation. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "num_reservation")
    private Reservation reservation;

    /** RG33 : au plus un chauffeur salarié. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "matricule_chauffeur")
    private Salarie chauffeur;

    /** RG46 : un bon n'est facturé qu'une seule fois ; null tant qu'il n'est pas facturé. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "num_facture")
    private Facture facture;

    /** RG40 : interventions d'atelier (réparations après casse) rattachées à ce bon. */
    @OneToMany(mappedBy = "bonTravail")
    private final List<Intervention> interventions = new ArrayList<>();

    /** Constructeur réservé à JPA. */
    protected BonTravail() {
    }

    /**
     * Crée un bon de travail sans réservation ni chauffeur (RG13, RG28 à RG30).
     *
     * @param compteurDepart compteur horaire au départ : obligatoire pour un automoteur, absent sinon
     * @param compteurRetour compteur horaire au retour : obligatoire pour un automoteur, absent sinon
     * @throws IllegalArgumentException si une donnée obligatoire, la quantité ou les compteurs sont invalides
     * @throws IllegalStateException    si le matériel est réformé (RG13)
     */
    public BonTravail(String numBon, Materiel materiel, Personne redacteur, LocalDate dateBon,
                      BigDecimal quantiteRealisee, BigDecimal compteurDepart, BigDecimal compteurRetour) {
        String numero = validerNumBon(numBon);
        Materiel materielValide = validerMateriel(materiel);
        Personne redacteurValide = validerRedacteur(redacteur);
        LocalDate date = validerDateBon(dateBon);
        BigDecimal quantite = validerQuantite(quantiteRealisee);
        BigDecimal depart = normaliserCompteur(compteurDepart, "Le compteur de départ");
        BigDecimal retour = normaliserCompteur(compteurRetour, "Le compteur de retour");
        validerCompteurs(materielValide, depart, retour);

        this.numBon = numero;
        this.materiel = materielValide;
        this.redacteur = redacteurValide;
        this.dateBon = date;
        this.quantiteRealisee = quantite;
        this.compteurDepart = depart;
        this.compteurRetour = retour;
    }

    // ---------- Validation ----------

    private static String validerNumBon(String numBon) {
        if (numBon == null || !FORMAT_NUM_BON.matcher(numBon).matches()) {
            throw new IllegalArgumentException(
                    "Le numéro de bon doit comporter exactement 4 chiffres (ex. 0412) : " + numBon);
        }
        return numBon;
    }

    private static Materiel validerMateriel(Materiel materiel) {
        if (materiel == null) {
            throw new IllegalArgumentException("Le matériel du bon de travail est obligatoire (RG28)");
        }
        materiel.verifierUtilisable();
        return materiel;
    }

    private static Personne validerRedacteur(Personne redacteur) {
        if (redacteur == null) {
            throw new IllegalArgumentException("La personne qui remplit le bon est obligatoire (RG28)");
        }
        if (redacteur.getExploitation() == null) {
            throw new IllegalArgumentException(
                    "La personne qui remplit le bon doit être rattachée à une exploitation (RG28)");
        }
        return redacteur;
    }

    private static LocalDate validerDateBon(LocalDate dateBon) {
        if (dateBon == null) {
            throw new IllegalArgumentException("La date du bon est obligatoire (RG28)");
        }
        return dateBon;
    }

    private static BigDecimal validerQuantite(BigDecimal quantite) {
        if (quantite == null) {
            throw new IllegalArgumentException("La quantité réalisée est obligatoire (RG29)");
        }
        if (quantite.signum() <= 0) {
            throw new IllegalArgumentException("La quantité réalisée doit être strictement positive (RG29)");
        }
        return verifierFormat(quantite, "La quantité réalisée", DECIMALES_QUANTITE, QUANTITE_MAX);
    }

    /** Compteur facultatif à ce stade (null accepté) ; s'il est renseigné : positif, une décimale au plus. */
    private static BigDecimal normaliserCompteur(BigDecimal compteur, String libelle) {
        if (compteur == null) {
            return null;
        }
        if (compteur.signum() < 0) {
            throw new IllegalArgumentException(libelle + " ne peut pas être négatif");
        }
        return verifierFormat(compteur, libelle, DECIMALES_COMPTEUR, COMPTEUR_MAX);
    }

    /** RG30 : compteurs obligatoires pour un automoteur, retour ≥ départ ; interdits pour un outil attelé. */
    private static void validerCompteurs(Materiel materiel, BigDecimal depart, BigDecimal retour) {
        if (!materiel.estAutomoteur()) {
            if (depart != null || retour != null) {
                throw new IllegalArgumentException(
                        "Les compteurs horaires ne concernent que les automoteurs (RG30)");
            }
            return;
        }
        if (depart == null || retour == null) {
            throw new IllegalArgumentException(
                    "Les compteurs de départ et de retour sont obligatoires pour un automoteur (RG30)");
        }
        if (retour.compareTo(depart) < 0) {
            throw new IllegalArgumentException(
                    "Le compteur de retour doit être supérieur ou égal au compteur de départ (RG30)");
        }
    }

    private static BigDecimal validerHeuresChauffeur(BigDecimal heures) {
        if (heures == null) {
            throw new IllegalArgumentException("Les heures du chauffeur sont obligatoires (RG33)");
        }
        if (heures.signum() <= 0) {
            throw new IllegalArgumentException("Les heures du chauffeur doivent être strictement positives (RG33)");
        }
        return verifierFormat(heures, "Les heures du chauffeur", DECIMALES_HEURES_CHAUFFEUR, HEURES_CHAUFFEUR_MAX);
    }

    private static BigDecimal verifierFormat(BigDecimal valeur, String libelle, int decimales, BigDecimal max) {
        if (valeur.stripTrailingZeros().scale() > decimales) {
            throw new IllegalArgumentException(
                    libelle + " ne doit pas comporter plus de " + decimales + " décimale(s)");
        }
        if (valeur.compareTo(max) > 0) {
            throw new IllegalArgumentException(libelle + " ne doit pas dépasser " + max);
        }
        return valeur.setScale(decimales);
    }

    private static String texteFacultatif(String texte, String debutMessageTropLong, int longueurMax) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        String valeur = texte.strip();
        if (valeur.length() > longueurMax) {
            throw new IllegalArgumentException(debutMessageTropLong + " " + longueurMax + " caractères");
        }
        return valeur;
    }

    /** Heures moteur entre deux compteurs (RG30), ou null pour un outil attelé. */
    private static BigDecimal ecart(BigDecimal depart, BigDecimal retour) {
        return (depart == null || retour == null) ? null : retour.subtract(depart);
    }

    /** RG35 : les heures chauffeur ne dépassent pas les heures moteur (contrôle seulement pour un automoteur). */
    private static void verifierHeuresChauffeurSousHeuresMoteur(BigDecimal heures, BigDecimal heuresMoteur) {
        if (heures != null && heuresMoteur != null && heures.compareTo(heuresMoteur) > 0) {
            throw new IllegalArgumentException("Les heures du chauffeur (" + heures
                    + " h) ne doivent pas dépasser les heures moteur du bon (" + heuresMoteur + " h) (RG35)");
        }
    }

    /**
     * RG26, RG32 : la réservation doit être confirmée, porter sur le même matériel, couvrir la date du bon et
     * avoir été demandée par une personne de la même exploitation.
     */
    private void verifierReservation(Reservation candidate, LocalDate date) {
        if (candidate.getStatut() == EtatReservation.ANNULEE) {
            throw new IllegalStateException("La réservation " + candidate.getNumReservation()
                    + " est annulée : elle ne peut donner lieu à aucun bon (RG26)");
        }
        if (candidate.getStatut() != EtatReservation.CONFIRMEE) {
            throw new IllegalStateException("La réservation " + candidate.getNumReservation()
                    + " n'est pas confirmée : elle ne peut pas encore donner lieu à un bon");
        }
        if (!materiel.equals(candidate.getMateriel())) {
            throw new IllegalArgumentException("La réservation " + candidate.getNumReservation()
                    + " porte sur un autre matériel que le bon (RG32)");
        }
        LocalDate debut = candidate.getDebut().toLocalDate();
        LocalDate fin = candidate.getFin().toLocalDate();
        if (date.isBefore(debut) || date.isAfter(fin)) {
            throw new IllegalArgumentException("La date du bon (" + date + ") doit être comprise dans la période"
                    + " de la réservation " + candidate.getNumReservation() + " (RG32)");
        }
        if (!memeExploitation(redacteur, candidate.getDemandeur())) {
            throw new IllegalArgumentException("La réservation " + candidate.getNumReservation()
                    + " a été faite par une autre exploitation que celle du bon");
        }
    }

    /** RG46 : un bon facturé est figé, son montant ne doit plus changer. */
    private void verifierNonFacture() {
        if (facture != null) {
            throw new IllegalStateException("Le bon " + numBon + " est facturé (facture " + facture.getNumFacture()
                    + ") : il ne peut plus être modifié ni supprimé (RG46)");
        }
    }

    /** Comparaison par SIRET via l'accesseur : l'exploitation relue en base peut être un proxy Hibernate. */
    private static boolean memeExploitation(Personne une, Personne autre) {
        Exploitation premiere = une.getExploitation();
        Exploitation seconde = autre.getExploitation();
        return premiere != null && seconde != null && Objects.equals(premiere.getSiret(), seconde.getSiret());
    }

    // ---------- Accesseurs ----------

    public String getNumBon() {
        return numBon;
    }

    public LocalDate getDateBon() {
        return dateBon;
    }

    public BigDecimal getQuantiteRealisee() {
        return quantiteRealisee;
    }

    public BigDecimal getCompteurDepart() {
        return compteurDepart;
    }

    public BigDecimal getCompteurRetour() {
        return compteurRetour;
    }

    public Materiel getMateriel() {
        return materiel;
    }

    public Personne getRedacteur() {
        return redacteur;
    }

    /** RG28 : l'exploitation facturée est celle de la personne qui a rempli le bon. */
    public Exploitation getExploitation() {
        return redacteur.getExploitation();
    }

    public String getCommuneTravail() {
        return communeTravail;
    }

    /** Commune facultative : null ou blanc efface la valeur. */
    public void setCommuneTravail(String communeTravail) {
        this.communeTravail = texteFacultatif(communeTravail, "La commune ne doit pas dépasser",
                LONGUEUR_MAX_COMMUNE);
    }

    public String getObservations() {
        return observations;
    }

    /** Observations facultatives : null ou blanc efface la valeur. */
    public void setObservations(String observations) {
        this.observations = texteFacultatif(observations, "Les observations ne doivent pas dépasser",
                LONGUEUR_MAX_OBSERVATIONS);
    }

    /** Heures moteur consommées (compteur de retour − compteur de départ), ou null pour un outil attelé. */
    public BigDecimal heuresMoteur() {
        return ecart(compteurDepart, compteurRetour);
    }

    /**
     * Corrige la date, la quantité et les compteurs du bon. Tout est validé avant d'être appliqué :
     * une correction refusée laisse le bon inchangé.
     *
     * @throws IllegalArgumentException si une valeur est invalide (RG29, RG30), si la nouvelle date sort de la
     *                                  réservation (RG32) ou si les heures moteur deviennent inférieures aux
     *                                  heures du chauffeur (RG35)
     */
    public void modifierRealisation(LocalDate dateBon, BigDecimal quantiteRealisee,
                                    BigDecimal compteurDepart, BigDecimal compteurRetour) {
        verifierNonFacture();
        LocalDate date = validerDateBon(dateBon);
        BigDecimal quantite = validerQuantite(quantiteRealisee);
        BigDecimal depart = normaliserCompteur(compteurDepart, "Le compteur de départ");
        BigDecimal retour = normaliserCompteur(compteurRetour, "Le compteur de retour");
        validerCompteurs(materiel, depart, retour);
        if (reservation != null) {
            verifierReservation(reservation, date);
        }
        verifierHeuresChauffeurSousHeuresMoteur(heuresChauffeur, ecart(depart, retour));

        this.dateBon = date;
        this.quantiteRealisee = quantite;
        this.compteurDepart = depart;
        this.compteurRetour = retour;
    }

    // ---------- Réservation (RG26, RG31, RG32) ----------

    public Reservation getReservation() {
        return reservation;
    }

    /**
     * Rattache le bon à une réservation, en remplacement de l'éventuelle réservation précédente, et maintient
     * l'association des deux côtés.
     *
     * @throws IllegalArgumentException si la réservation est absente, porte sur un autre matériel, ne couvre pas
     *                                  la date du bon ou vient d'une autre exploitation (RG32)
     * @throws IllegalStateException    si la réservation est annulée (RG26) ou pas encore confirmée
     */
    public void rattacherReservation(Reservation nouvelle) {
        verifierNonFacture();
        if (nouvelle == null) {
            throw new IllegalArgumentException("La réservation est obligatoire ; utilisez detacherReservation()");
        }
        if (nouvelle.equals(reservation)) {
            return;
        }
        verifierReservation(nouvelle, dateBon);
        Reservation ancienne = reservation;
        this.reservation = nouvelle;
        nouvelle.ajouterBon(this);
        if (ancienne != null) {
            ancienne.retirerBon(this);
        }
    }

    /** Détache le bon de sa réservation (des deux côtés) ; sans effet s'il n'en a pas. */
    public void detacherReservation() {
        verifierNonFacture();
        if (reservation == null) {
            return;
        }
        Reservation ancienne = reservation;
        this.reservation = null;
        ancienne.retirerBon(this);
    }

    // ---------- Chauffeur (RG33, RG35, RG37) ----------

    public Salarie getChauffeur() {
        return chauffeur;
    }

    public BigDecimal getHeuresChauffeur() {
        return heuresChauffeur;
    }

    /**
     * Affecte le chauffeur du bon (un seul, RG33) avec ses heures facturées ; remplace le chauffeur précédent.
     *
     * @throws IllegalArgumentException si le salarié est absent, n'est pas chauffeur-mécanicien (RG37), si les
     *                                  heures sont invalides ou dépassent les heures moteur (RG35)
     */
    public void affecterChauffeur(Salarie salarie, BigDecimal heures) {
        verifierNonFacture();
        if (salarie == null) {
            throw new IllegalArgumentException("Le chauffeur est obligatoire ; utilisez retirerChauffeur()");
        }
        if (!salarie.peutConduire()) {
            throw new IllegalArgumentException("Le salarié " + salarie.getMatricule()
                    + " n'est pas chauffeur-mécanicien : il ne peut pas être chauffeur sur un bon (RG37)");
        }
        BigDecimal heuresValides = validerHeuresChauffeur(heures);
        verifierHeuresChauffeurSousHeuresMoteur(heuresValides, heuresMoteur());
        this.chauffeur = salarie;
        this.heuresChauffeur = heuresValides;
    }

    /** Retire le chauffeur et ses heures ; sans effet s'il n'y en a pas. */
    public void retirerChauffeur() {
        verifierNonFacture();
        this.chauffeur = null;
        this.heuresChauffeur = null;
    }

    // ---------- Interventions et franchises (RG40, RG41, RG47) ----------

    public List<Intervention> getInterventions() {
        return Collections.unmodifiableList(interventions);
    }

    /**
     * Associe une intervention à ce bon (maintien de l'association bidirectionnelle). Appelée par
     * {@link Intervention}, qui contrôle la cohérence casse / bon / franchise (RG40, RG41).
     *
     * @throws IllegalArgumentException si l'intervention est absente ou n'est pas rattachée à ce bon
     * @throws IllegalStateException    si le bon est déjà facturé et que l'intervention porte une franchise (RG47)
     */
    public void ajouterIntervention(Intervention intervention) {
        if (intervention == null) {
            throw new IllegalArgumentException("L'intervention est obligatoire");
        }
        if (!this.equals(intervention.getBonTravail())) {
            throw new IllegalArgumentException("L'intervention " + intervention.getNumFicheAtelier()
                    + " n'est pas rattachée au bon " + numBon);
        }
        if (interventions.stream().noneMatch(i -> i == intervention || i.equals(intervention))) {
            verifierFranchiseModifiable(intervention);
            interventions.add(intervention);
        }
    }

    /**
     * Retire une intervention de ce bon, par exemple avant de la supprimer.
     *
     * @throws IllegalStateException si le bon est facturé et que l'intervention porte une franchise (RG47)
     */
    public void retirerIntervention(Intervention intervention) {
        if (intervention == null) {
            throw new IllegalArgumentException("L'intervention est obligatoire");
        }
        if (interventions.stream().anyMatch(i -> i == intervention || i.equals(intervention))) {
            verifierFranchiseModifiable(intervention);
            interventions.removeIf(i -> i == intervention || i.equals(intervention));
        }
    }

    /** Une franchise ajoutée ou retirée après facturation changerait le total d'une facture déjà émise. */
    private void verifierFranchiseModifiable(Intervention intervention) {
        if (facture != null && intervention.getMontantFranchise() != null) {
            throw new IllegalStateException("Le bon " + numBon + " est déjà facturé (facture "
                    + facture.getNumFacture() + ") : sa franchise de casse ne peut plus changer (RG47)");
        }
    }

    /** Somme des franchises de casse des interventions rattachées à ce bon (RG41, RG47), au centime. */
    public BigDecimal montantFranchises() {
        return interventions.stream()
                .map(Intervention::getMontantFranchise)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO.setScale(DECIMALES_MONTANT), BigDecimal::add);
    }

    // ---------- Facture (RG45, RG46) ----------

    public Facture getFacture() {
        return facture;
    }

    /** RG46 : vrai si le bon est déjà sur une facture. */
    public boolean estFacture() {
        return facture != null;
    }

    /**
     * Enregistre la facture du bon (côté bon de l'association bidirectionnelle). Appelée par
     * {@code Facture.ajouterBon}, qui contrôle l'exploitation et le mois (RG45).
     *
     * @throws IllegalArgumentException si la facture est absente ou ne contient pas ce bon
     * @throws IllegalStateException    si le bon est déjà facturé (RG46)
     */
    public void affecterFacture(Facture nouvelle) {
        if (nouvelle == null) {
            throw new IllegalArgumentException("La facture est obligatoire");
        }
        verifierNonFacture();
        if (!nouvelle.getBons().contains(this)) {
            throw new IllegalArgumentException("Le bon " + numBon + " doit être ajouté par Facture.ajouterBon");
        }
        this.facture = nouvelle;
    }

    /**
     * Libère le bon de sa facture, quand la facture est supprimée. Appelée par la facture après avoir retiré
     * le bon de sa liste ; sans effet si le bon n'est pas facturé.
     *
     * @throws IllegalArgumentException si la facture contient encore ce bon
     */
    public void retirerFacture() {
        if (facture == null) {
            return;
        }
        if (facture.getBons().contains(this)) {
            throw new IllegalArgumentException("Le bon " + numBon + " est encore sur la facture "
                    + facture.getNumFacture());
        }
        this.facture = null;
    }

    // ---------- Montant (RG19, RG27, RG33) ----------

    /**
     * Quantité réalisée × tarif de la catégorie pour l'année du bon (RG19), au centime.
     *
     * @throws IllegalStateException si la catégorie n'a pas de tarif pour l'année du bon
     */
    public BigDecimal montantUtilisation() {
        BigDecimal prix = materiel.getCategorie().tarifPour(dateBon.getYear()).getPrixUnitaire();
        return quantiteRealisee.multiply(prix).setScale(DECIMALES_MONTANT, RoundingMode.HALF_UP);
    }

    /**
     * Heures du chauffeur × son taux horaire pour l'année du bon (RG33), au centime ; zéro sans chauffeur.
     *
     * @throws IllegalStateException si le chauffeur n'a pas de taux horaire pour l'année du bon
     */
    public BigDecimal montantChauffeur() {
        if (chauffeur == null) {
            return BigDecimal.ZERO.setScale(DECIMALES_MONTANT);
        }
        BigDecimal taux = chauffeur.tauxPour(dateBon.getYear()).getTauxHoraire();
        return heuresChauffeur.multiply(taux).setScale(DECIMALES_MONTANT, RoundingMode.HALF_UP);
    }

    /**
     * Montant HT du bon : utilisation du matériel plus main-d'œuvre du chauffeur, aux prix de l'année du bon.
     *
     * @throws IllegalStateException si le tarif de la catégorie ou le taux du chauffeur manque pour cette année
     */
    public BigDecimal montantHT() {
        return montantUtilisation().add(montantChauffeur());
    }

    /** Vrai si le tarif de la catégorie et, le cas échéant, le taux du chauffeur existent pour l'année du bon. */
    public boolean montantCalculable() {
        int annee = dateBon.getYear();
        boolean tarifConnu = materiel.getCategorie().getTarifs().stream()
                .anyMatch(tarif -> tarif.getAnnee() == annee);
        boolean tauxConnu = chauffeur == null || chauffeur.getTauxHoraires().stream()
                .anyMatch(taux -> taux.getAnnee() == annee);
        return tarifConnu && tauxConnu;
    }

    // ---------- Identité ----------

    /** Égalité sur le numéro de bon ; l'accesseur est utilisé pour rester juste avec un proxy Hibernate. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BonTravail autre)) {
            return false;
        }
        return numBon != null && numBon.equals(autre.getNumBon());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(numBon);
    }

    @Override
    public String toString() {
        return "BonTravail{numBon='" + numBon + "', dateBon=" + dateBon
                + ", quantiteRealisee=" + quantiteRealisee + "}";
    }
}
