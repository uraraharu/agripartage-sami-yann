package fr.lns.agripartage.web.categorie;

import fr.lns.agripartage.api.categorie.CategorieDTO;
import fr.lns.agripartage.api.categorie.UniteFacturation;

/**
 * Modèle de formulaire Thymeleaf pour la création et la modification d'une catégorie.
 * Aucune règle ici : l'API contrôle le libellé et refuse un changement d'unité (RG17).
 */
public class FormulaireCategorie {

    private Integer id;
    private String libelle;
    private UniteFacturation uniteFacturation;

    public static FormulaireCategorie depuis(CategorieDTO dto) {
        FormulaireCategorie formulaire = new FormulaireCategorie();
        formulaire.setId(dto.id());
        formulaire.setLibelle(dto.libelle());
        formulaire.setUniteFacturation(dto.uniteFacturation());
        return formulaire;
    }

    public CategorieDTO versDto() {
        return new CategorieDTO(id, libelle, uniteFacturation);
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public UniteFacturation getUniteFacturation() {
        return uniteFacturation;
    }

    public void setUniteFacturation(UniteFacturation uniteFacturation) {
        this.uniteFacturation = uniteFacturation;
    }
}
