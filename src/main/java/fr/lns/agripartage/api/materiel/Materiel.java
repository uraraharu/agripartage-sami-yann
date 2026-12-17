package fr.lns.agripartage.api.materiel;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.intervention.Intervention;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.reservation.Reservation;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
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
 * Matériel de la CUMA, identifié par son numéro d'inventaire (RG7).
 * <p>
 * RG9 : un matériel est soit un automoteur, soit un outil attelé, jamais les deux. La classe est donc abstraite
 * et chaque famille est une sous-classe, stockée dans sa propre table (stratégie {@code JOINED}) ;
 * la colonne {@code type_materiel} indique la famille.
 */
@Entity
@Table(name = "materiel")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "type_materiel", length = 20)
public abstract class Materiel {

    private static final Pattern FORMAT_NUM_INVENTAIRE = Pattern.compile("[A-Z]{3}-\\d{2}");
    private static final int LONGUEUR_MAX_NUM_INVENTAIRE = 10;
    private static final int LONGUEUR_MAX_DESIGNATION = 100;
    private static final int LONGUEUR_MAX_MARQUE = 50;
    private static final int LONGUEUR_MAX_MODELE = 50;
    private static final int DECIMALES_PRIX = 2;
    private static final BigDecimal PRIX_ACHAT_MAX = new BigDecimal("99999999.99");

    @Id
    @Column(name = "num_inventaire", length = LONGUEUR_MAX_NUM_INVENTAIRE, nullable = false, unique = true,
            updatable = false)
    private String numInventaire;

    @Column(name = "designation", length = LONGUEUR_MAX_DESIGNATION, nullable = false)
    private String designation;

    @Column(name = "marque", length = LONGUEUR_MAX_MARQUE)
    private String marque;

    @Column(name = "modele", length = LONGUEUR_MAX_MODELE)
    private String modele;

    @Column(name = "date_achat")
    private LocalDate dateAchat;

    @Column(name = "prix_achat", precision = 10, scale = DECIMALES_PRIX)
    private BigDecimal prixAchat;

    @Enumerated(EnumType.STRING)
    @Column(name = "etat_materiel", length = 20, nullable = false)
    private EtatMateriel etat;

    /** RG8 : un matériel appartient à une seule catégorie. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_categorie", nullable = false)
    private Categorie categorie;

    /**
     * RG14 : un seul responsable par matériel (une personne adhérente) ; une personne peut être responsable
     * de 0 à n matériels. Association unidirectionnelle : la personne n'a pas besoin de lister ses matériels.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_personne", nullable = false)
    private Personne responsable;

    /** RG20, RG25 : réservations portant sur ce matériel. */
    @OneToMany(mappedBy = "materiel")
    private final List<Reservation> reservations = new ArrayList<>();

    /** RG38 : interventions d'atelier réalisées sur ce matériel. */
    @OneToMany(mappedBy = "materiel")
    private final List<Intervention> interventions = new ArrayList<>();

    /** Constructeur réservé à JPA. */
    protected Materiel() {
    }

    /**
     * Crée un matériel disponible (RG12).
     *
     * @throws IllegalArgumentException si le numéro d'inventaire, la désignation, la catégorie ou le responsable
     *                                  est invalide
     */
    protected Materiel(String numInventaire, String designation, Categorie categorie, Personne responsable) {
        String numero = validerNumInventaire(numInventaire);
        String libelle = texteObligatoire(designation, "La désignation du matériel", LONGUEUR_MAX_DESIGNATION);
        Categorie categorieValidee = validerCategorie(categorie);
        Personne responsableValide = validerResponsable(responsable);
        this.numInventaire = numero;
        this.designation = libelle;
        this.categorie = categorieValidee;
        this.responsable = responsableValide;
        this.etat = EtatMateriel.DISPONIBLE;
    }

    // ---------- Validation ----------

    /** RG7 : format XXX-NN (trois lettres majuscules, un tiret, deux chiffres), par exemple MOI-01. */
    private static String validerNumInventaire(String numInventaire) {
        if (numInventaire == null || !FORMAT_NUM_INVENTAIRE.matcher(numInventaire).matches()) {
            throw new IllegalArgumentException(
                    "Le numéro d'inventaire doit respecter le format XXX-NN (ex. MOI-01) : " + numInventaire);
        }
        return numInventaire;
    }

    private static Categorie validerCategorie(Categorie categorie) {
        if (categorie == null) {
            throw new IllegalArgumentException("La catégorie du matériel est obligatoire");
        }
        return categorie;
    }

    private static Personne validerResponsable(Personne responsable) {
        if (responsable == null) {
            throw new IllegalArgumentException("Le responsable du matériel est obligatoire (RG14)");
        }
        if (responsable.getExploitation() == null) {
            throw new IllegalArgumentException(
                    "Le responsable du matériel doit être une personne adhérente, rattachée à une exploitation (RG14)");
        }
        return responsable;
    }

    private static String texteObligatoire(String texte, String libelleChamp, int longueurMax) {
        if (texte == null || texte.isBlank()) {
            throw new IllegalArgumentException(libelleChamp + " est obligatoire");
        }
        return verifierLongueur(texte.strip(), libelleChamp, longueurMax);
    }

    /** Texte facultatif : null ou blanc donne null. */
    private static String texteFacultatif(String texte, String libelleChamp, int longueurMax) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        return verifierLongueur(texte.strip(), libelleChamp, longueurMax);
    }

    private static String verifierLongueur(String valeur, String libelleChamp, int longueurMax) {
        if (valeur.length() > longueurMax) {
            throw new IllegalArgumentException(
                    libelleChamp + " ne doit pas dépasser " + longueurMax + " caractères");
        }
        return valeur;
    }

    private static BigDecimal validerPrixAchat(BigDecimal prix) {
        if (prix == null) {
            return null;
        }
        if (prix.signum() < 0) {
            throw new IllegalArgumentException("Le prix d'achat ne peut pas être négatif");
        }
        if (prix.stripTrailingZeros().scale() > DECIMALES_PRIX) {
            throw new IllegalArgumentException(
                    "Le prix d'achat ne doit pas comporter plus de " + DECIMALES_PRIX + " décimales");
        }
        if (prix.compareTo(PRIX_ACHAT_MAX) > 0) {
            throw new IllegalArgumentException("Le prix d'achat ne doit pas dépasser " + PRIX_ACHAT_MAX);
        }
        return prix.setScale(DECIMALES_PRIX);
    }

    // ---------- Accesseurs ----------

    public String getNumInventaire() {
        return numInventaire;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = texteObligatoire(designation, "La désignation du matériel", LONGUEUR_MAX_DESIGNATION);
    }

    public String getMarque() {
        return marque;
    }

    /** Marque facultative : null ou blanc efface la valeur. */
    public void setMarque(String marque) {
        this.marque = texteFacultatif(marque, "La marque", LONGUEUR_MAX_MARQUE);
    }

    public String getModele() {
        return modele;
    }

    /** Modèle facultatif : null ou blanc efface la valeur. */
    public void setModele(String modele) {
        this.modele = texteFacultatif(modele, "Le modèle", LONGUEUR_MAX_MODELE);
    }

    public LocalDate getDateAchat() {
        return dateAchat;
    }

    /** Date d'achat facultative : null efface la valeur. */
    public void setDateAchat(LocalDate dateAchat) {
        this.dateAchat = dateAchat;
    }

    public BigDecimal getPrixAchat() {
        return prixAchat;
    }

    /** Prix d'achat facultatif (null efface la valeur), positif ou nul, au centime près. */
    public void setPrixAchat(BigDecimal prixAchat) {
        this.prixAchat = validerPrixAchat(prixAchat);
    }

    public Categorie getCategorie() {
        return categorie;
    }

    /** RG8 : change la catégorie du matériel (une seule catégorie à la fois). */
    public void setCategorie(Categorie categorie) {
        this.categorie = validerCategorie(categorie);
    }

    /**
     * Vrai pour un automoteur, qui a un compteur horaire (RG10, RG30). Méthode redéfinie par {@link Automoteur}
     * plutôt qu'un {@code instanceof} : un matériel relu en base par une association paresseuse est un proxy
     * Hibernate de {@code Materiel}, jamais une instance d'{@code Automoteur}.
     */
    public boolean estAutomoteur() {
        return false;
    }

    // ---------- Responsable (RG14) ----------

    public Personne getResponsable() {
        return responsable;
    }

    /** Confie le matériel à un autre responsable (un seul à la fois). */
    public void setResponsable(Personne responsable) {
        this.responsable = validerResponsable(responsable);
    }

    /**
     * RG24 : vrai si la personne est le responsable du matériel, seul habilité à confirmer ses réservations.
     * Comparaison par {@code getId()} : le responsable relu en base est un proxy Hibernate, dont les champs
     * ne sont pas renseignés.
     */
    public boolean estResponsable(Personne personne) {
        if (personne == null) {
            return false;
        }
        if (responsable == personne) {
            return true;
        }
        Integer idResponsable = responsable.getId();
        return idResponsable != null && idResponsable.equals(personne.getId());
    }

    // ---------- Réservations (RG20, RG25) ----------

    public List<Reservation> getReservations() {
        return Collections.unmodifiableList(reservations);
    }

    /** Associe une réservation à ce matériel (maintien de l'association bidirectionnelle). */
    public void ajouterReservation(Reservation reservation) {
        if (reservation == null) {
            throw new IllegalArgumentException("La réservation est obligatoire");
        }
        if (!this.equals(reservation.getMateriel())) {
            throw new IllegalArgumentException("La réservation ne porte pas sur ce matériel");
        }
        if (reservations.stream().noneMatch(r -> r == reservation || r.equals(reservation))) {
            reservations.add(reservation);
        }
    }

    // ---------- Interventions et coût d'entretien (RG38) ----------

    public List<Intervention> getInterventions() {
        return Collections.unmodifiableList(interventions);
    }

    /** Associe une intervention à ce matériel (maintien de l'association bidirectionnelle). */
    public void ajouterIntervention(Intervention intervention) {
        if (intervention == null) {
            throw new IllegalArgumentException("L'intervention est obligatoire");
        }
        if (!this.equals(intervention.getMateriel())) {
            throw new IllegalArgumentException("L'intervention ne porte pas sur ce matériel");
        }
        if (interventions.stream().noneMatch(i -> i == intervention || i.equals(intervention))) {
            interventions.add(intervention);
        }
    }

    /** Retire une intervention de ce matériel (lors de sa suppression). */
    public void retirerIntervention(Intervention intervention) {
        if (intervention != null) {
            interventions.removeIf(i -> i == intervention || i.equals(intervention));
        }
    }

    /**
     * Coût d'entretien annuel du matériel : somme du coût des pièces et du coût de main-d'œuvre
     * de toutes les interventions réalisées durant l'année demandée.
     *
     * @throws IllegalStateException si le taux horaire d'un salarié intervenant manque pour cette année
     */
    public BigDecimal coutEntretien(int annee) {
        return interventions.stream()
                .filter(intervention -> intervention.getDateIntervention().getYear() == annee)
                .map(Intervention::coutTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(DECIMALES_PRIX, RoundingMode.HALF_UP);
    }

    // ---------- État ----------

    public EtatMateriel getEtat() {
        return etat;
    }

    /**
     * Change l'état du matériel (RG12).
     *
     * @throws IllegalArgumentException si l'état est absent
     * @throws IllegalStateException    si le matériel est réformé : la réforme est définitive (RG13)
     */
    public void setEtat(EtatMateriel etat) {
        if (etat == null) {
            throw new IllegalArgumentException("L'état du matériel est obligatoire");
        }
        if (estReforme() && etat != EtatMateriel.REFORME) {
            throw new IllegalStateException(
                    "Le matériel " + numInventaire + " est réformé : son état ne peut plus changer (RG13)");
        }
        this.etat = etat;
    }

    /** Vrai si le matériel peut être confirmé sur une réservation ou sorti du hangar. */
    public boolean estDisponible() {
        return etat == EtatMateriel.DISPONIBLE;
    }

    public boolean estReforme() {
        return etat == EtatMateriel.REFORME;
    }

    /**
     * RG13 : à appeler avant de réserver ou d'utiliser le matériel.
     *
     * @throws IllegalStateException si le matériel est réformé
     */
    public void verifierUtilisable() {
        if (estReforme()) {
            throw new IllegalStateException(
                    "Le matériel " + numInventaire + " est réformé : il ne peut plus être réservé ni utilisé (RG13)");
        }
    }

    // ---------- Identité ----------

    /** Égalité sur le numéro d'inventaire ; l'accesseur est utilisé pour rester juste avec un proxy Hibernate. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Materiel autre)) {
            return false;
        }
        return numInventaire != null && numInventaire.equals(autre.getNumInventaire());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(numInventaire);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{numInventaire='" + numInventaire + "', designation='" + designation
                + "', etat=" + etat + "}";
    }
}
