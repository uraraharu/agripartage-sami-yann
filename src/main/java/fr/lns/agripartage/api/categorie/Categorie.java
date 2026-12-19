package fr.lns.agripartage.api.categorie;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Catégorie de matériel : regroupe des matériels facturés de la même façon (RG8, RG16, RG17).
 */
@Entity
@Table(name = "categorie")
public class Categorie {

    private static final int LONGUEUR_MAX_LIBELLE = 50;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_categorie", nullable = false, updatable = false)
    private Integer id;

    @Column(name = "libelle_categorie", length = LONGUEUR_MAX_LIBELLE, nullable = false, unique = true)
    private String libelle;

    @Enumerated(EnumType.STRING)
    @Column(name = "unite_facturation", length = 10, nullable = false, updatable = false)
    private UniteFacturation uniteFacturation;

    /** RG18 / RG19 : un tarif par année, les anciens tarifs sont conservés. */
    @OneToMany(mappedBy = "categorie", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Tarif> tarifs = new ArrayList<>();

    /** Constructeur réservé à JPA. */
    protected Categorie() {
    }

    public Categorie(String libelle, UniteFacturation uniteFacturation) {
        if (uniteFacturation == null) {
            throw new IllegalArgumentException("L'unité de facturation est obligatoire");
        }
        this.uniteFacturation = uniteFacturation;
        setLibelle(libelle);
    }

    // ---------- Accesseurs ----------

    public Integer getId() {
        return id;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        if (libelle == null || libelle.isBlank()) {
            throw new IllegalArgumentException("Le libellé de la catégorie est obligatoire");
        }
        String valeur = libelle.strip();
        if (valeur.length() > LONGUEUR_MAX_LIBELLE) {
            throw new IllegalArgumentException(
                    "Le libellé de la catégorie ne doit pas dépasser " + LONGUEUR_MAX_LIBELLE + " caractères");
        }
        this.libelle = valeur;
    }

    /** RG17 : une seule unité, fixée à la création (les quantités des bons sont exprimées dans cette unité). */
    public UniteFacturation getUniteFacturation() {
        return uniteFacturation;
    }

    // ---------- Tarifs ----------

    /** Tarifs de la catégorie, du plus ancien au plus récent (liste non modifiable). */
    public List<Tarif> getTarifs() {
        return tarifs.stream().sorted(Comparator.comparingInt(Tarif::getAnnee)).toList();
    }

    /**
     * Enregistre le tarif voté en AG pour une année (RG18) et maintient l'association des deux côtés.
     *
     * @throws IllegalArgumentException si l'année ou le prix est invalide
     * @throws IllegalStateException    si la catégorie a déjà un tarif pour cette année
     */
    public Tarif ajouterTarif(int annee, BigDecimal prixUnitaire) {
        if (chercherTarif(annee) != null) {
            throw new IllegalStateException(
                    "La catégorie « " + libelle + " » a déjà un tarif pour l'année " + annee + " (RG18)");
        }
        Tarif tarif = new Tarif(this, annee, prixUnitaire);
        tarifs.add(tarif);
        return tarif;
    }

    /**
     * Tarif à appliquer pour une année, par exemple celle d'un bon de travail (RG19).
     *
     * @throws IllegalStateException si aucun tarif n'a été voté pour cette année
     */
    public Tarif tarifPour(int annee) {
        Tarif tarif = chercherTarif(annee);
        if (tarif == null) {
            throw new IllegalStateException("Aucun tarif pour la catégorie « " + libelle + " » en " + annee);
        }
        return tarif;
    }

    private Tarif chercherTarif(int annee) {
        return tarifs.stream().filter(tarif -> tarif.getAnnee() == annee).findFirst().orElse(null);
    }

    // ---------- Identité ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Categorie autre)) {
            return false;
        }
        return id != null && id.equals(autre.id);
    }

    @Override
    public int hashCode() {
        return Categorie.class.hashCode();
    }

    @Override
    public String toString() {
        return "Categorie{id=" + id + ", libelle='" + libelle + "', uniteFacturation=" + uniteFacturation + "}";
    }
}
