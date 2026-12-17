package fr.lns.agripartage.api.materiel;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.personne.Personne;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Outil attelé à un tracteur (charrue, semoir…) : il a une largeur de travail et demande une puissance
 * minimale de tracteur (RG11).
 * <p>
 * Stocké dans la table {@code outil_attele}, jointe à {@code materiel} par le numéro d'inventaire (RG9, {@code JOINED}).
 */
@Entity
@Table(name = "outil_attele")
@DiscriminatorValue("OUTIL_ATTELE")
@PrimaryKeyJoinColumn(name = "num_inventaire")
public class OutilAttele extends Materiel {

    private static final int PUISSANCE_MIN_CH = 1;
    private static final int DECIMALES_LARGEUR = 2;
    private static final BigDecimal LARGEUR_MAX_M = new BigDecimal("999.99");

    @Column(name = "largeur_travail_m", nullable = false, precision = 5, scale = DECIMALES_LARGEUR)
    private BigDecimal largeurTravailM;

    @Column(name = "puissance_min_ch", nullable = false)
    private int puissanceMinCh;

    /** Constructeur réservé à JPA. */
    protected OutilAttele() {
    }

    /**
     * Crée un outil attelé disponible.
     *
     * @param largeurTravailM largeur de travail en mètres (deux décimales au plus)
     * @param puissanceMinCh  puissance minimale du tracteur nécessaire pour l'atteler, en chevaux
     * @throws IllegalArgumentException si une donnée du matériel, la largeur ou la puissance est invalide
     */
    public OutilAttele(String numInventaire, String designation, Categorie categorie, Personne responsable,
                       BigDecimal largeurTravailM, int puissanceMinCh) {
        super(numInventaire, designation, categorie, responsable);
        BigDecimal largeur = validerLargeur(largeurTravailM);
        setPuissanceMinCh(puissanceMinCh);
        this.largeurTravailM = largeur;
    }

    // ---------- Validation ----------

    private static BigDecimal validerLargeur(BigDecimal largeur) {
        if (largeur == null) {
            throw new IllegalArgumentException("La largeur de travail est obligatoire");
        }
        if (largeur.signum() <= 0) {
            throw new IllegalArgumentException("La largeur de travail doit être strictement positive");
        }
        if (largeur.stripTrailingZeros().scale() > DECIMALES_LARGEUR) {
            throw new IllegalArgumentException(
                    "La largeur de travail ne doit pas comporter plus de " + DECIMALES_LARGEUR + " décimales");
        }
        if (largeur.compareTo(LARGEUR_MAX_M) > 0) {
            throw new IllegalArgumentException("La largeur de travail ne doit pas dépasser " + LARGEUR_MAX_M + " m");
        }
        return largeur.setScale(DECIMALES_LARGEUR);
    }

    // ---------- Accesseurs ----------

    /** RG11 : largeur de travail en mètres. */
    public BigDecimal getLargeurTravailM() {
        return largeurTravailM;
    }

    public void setLargeurTravailM(BigDecimal largeurTravailM) {
        this.largeurTravailM = validerLargeur(largeurTravailM);
    }

    /** RG11 : puissance minimale du tracteur, en chevaux. */
    public int getPuissanceMinCh() {
        return puissanceMinCh;
    }

    public void setPuissanceMinCh(int puissanceMinCh) {
        if (puissanceMinCh < PUISSANCE_MIN_CH) {
            throw new IllegalArgumentException(
                    "La puissance minimale du tracteur doit être strictement positive : " + puissanceMinCh);
        }
        this.puissanceMinCh = puissanceMinCh;
    }
}
