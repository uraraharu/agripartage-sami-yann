package fr.lns.agripartage.categorie;

/** Représentation d'une catégorie renvoyée par l'API. */
public record CategorieReponse(Integer id, String libelle, UniteFacturation uniteFacturation) {

    public static CategorieReponse depuis(Categorie categorie) {
        return new CategorieReponse(categorie.getId(), categorie.getLibelle(), categorie.getUniteFacturation());
    }
}
