package fr.lns.agripartage.api.materiel;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.personne.Personne;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Matériel automoteur (tracteur, moissonneuse…) : il a une puissance et un compteur horaire (RG10).
 * <p>
 * Stocké dans la table {@code automoteur}, jointe à {@code materiel} par le numéro d'inventaire (RG9, {@code JOINED}).
 */
@Entity
@Table(name = "automoteur")
@DiscriminatorValue("AUTOMOTEUR")
@PrimaryKeyJoinColumn(name = "num_inventaire")
public class Automoteur extends Materiel {

    private static final int PUISSANCE_MIN_CH = 1;
    private static final int DECIMALES_COMPTEUR = 1;
    private static final BigDecimal COMPTEUR_MAX = new BigDecimal("9999999.9");
    private static final int LONGUEUR_MAX_IMMATRICULATION = 10;

    @Column(name = "puissance_ch", nullable = false)
    private int puissanceCh;

    @Column(name = "compteur_horaire", nullable = false, precision = 8, scale = DECIMALES_COMPTEUR)
    private BigDecimal compteurHoraire;

    /** RG10 : facultative, unique si renseignée (plusieurs automoteurs peuvent ne pas en avoir). */
    @Column(name = "immatriculation", length = LONGUEUR_MAX_IMMATRICULATION, unique = true)
    private String immatriculation;

    /** Constructeur réservé à JPA. */
    protected Automoteur() {
    }

    /**
     * Crée un automoteur disponible.
     *
     * @param compteurHoraire relevé du compteur horaire à l'entrée dans le parc (en heures, une décimale)
     * @throws IllegalArgumentException si une donnée du matériel, la puissance ou le compteur est invalide
     */
    public Automoteur(String numInventaire, String designation, Categorie categorie, Personne responsable,
                      int puissanceCh, BigDecimal compteurHoraire) {
        super(numInventaire, designation, categorie, responsable);
        BigDecimal compteur = validerCompteur(compteurHoraire);
        setPuissanceCh(puissanceCh);
        this.compteurHoraire = compteur;
    }

    // ---------- Validation ----------

    private static BigDecimal validerCompteur(BigDecimal compteur) {
        if (compteur == null) {
            throw new IllegalArgumentException("Le compteur horaire est obligatoire");
        }
        if (compteur.signum() < 0) {
            throw new IllegalArgumentException("Le compteur horaire ne peut pas être négatif");
        }
        if (compteur.stripTrailingZeros().scale() > DECIMALES_COMPTEUR) {
            throw new IllegalArgumentException(
                    "Le compteur horaire ne doit pas comporter plus de " + DECIMALES_COMPTEUR + " décimale");
        }
        if (compteur.compareTo(COMPTEUR_MAX) > 0) {
            throw new IllegalArgumentException("Le compteur horaire ne doit pas dépasser " + COMPTEUR_MAX);
        }
        return compteur.setScale(DECIMALES_COMPTEUR);
    }

    // ---------- Accesseurs ----------

    public int getPuissanceCh() {
        return puissanceCh;
    }

    /** RG10 : puissance en chevaux, strictement positive. */
    public void setPuissanceCh(int puissanceCh) {
        if (puissanceCh < PUISSANCE_MIN_CH) {
            throw new IllegalArgumentException("La puissance doit être strictement positive : " + puissanceCh);
        }
        this.puissanceCh = puissanceCh;
    }

    public String getImmatriculation() {
        return immatriculation;
    }

    /**
     * Immatriculation facultative : null ou blanc efface la valeur. Elle est mise en majuscules pour que
     * l'unicité (contrôlée en base et par le service) ne dépende pas de la casse.
     */
    public void setImmatriculation(String immatriculation) {
        if (immatriculation == null || immatriculation.isBlank()) {
            this.immatriculation = null;
            return;
        }
        String valeur = immatriculation.strip().toUpperCase(Locale.ROOT);
        if (valeur.length() > LONGUEUR_MAX_IMMATRICULATION) {
            throw new IllegalArgumentException(
                    "L'immatriculation ne doit pas dépasser " + LONGUEUR_MAX_IMMATRICULATION + " caractères");
        }
        this.immatriculation = valeur;
    }

    /** Un automoteur a un compteur horaire, relevé au départ et au retour sur chaque bon de travail (RG30). */
    @Override
    public boolean estAutomoteur() {
        return true;
    }

    // ---------- Compteur horaire (RG15) ----------

    /** Compteur horaire actuel, en heures (dernier compteur de retour saisi). */
    public BigDecimal getCompteurHoraire() {
        return compteurHoraire;
    }

    /**
     * Enregistre un nouveau relevé du compteur horaire, par exemple le compteur de retour d'un bon de travail.
     * Pas de setter : RG15, le compteur ne peut qu'augmenter (un relevé égal est accepté).
     *
     * @throws IllegalArgumentException si le relevé est invalide ou inférieur au compteur actuel
     */
    public void enregistrerCompteur(BigDecimal nouveauCompteur) {
        BigDecimal releve = validerCompteur(nouveauCompteur);
        if (releve.compareTo(compteurHoraire) < 0) {
            throw new IllegalArgumentException("Le compteur horaire ne peut qu'augmenter : relevé " + releve
                    + " h inférieur au compteur actuel " + compteurHoraire + " h (RG15)");
        }
        this.compteurHoraire = releve;
    }
}
