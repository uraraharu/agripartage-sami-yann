package fr.lns.agripartage.model;

import fr.lns.agripartage.model.enums.UniteFacturation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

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
