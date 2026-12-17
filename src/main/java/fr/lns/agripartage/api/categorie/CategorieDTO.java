package fr.lns.agripartage.api.categorie;

/**
 * Représentation d'une catégorie échangée par l'API, en entrée comme en sortie.
 * L'identifiant est généré par la base : ignoré en création, pris dans l'URL en modification.
 * L'unité de facturation est fixée à la création (RG17).
 */
public record CategorieDTO(Integer id, String libelle, UniteFacturation uniteFacturation) {

    public static CategorieDTO depuis(Categorie categorie) {
        return new CategorieDTO(categorie.getId(), categorie.getLibelle(), categorie.getUniteFacturation());
    }
}
