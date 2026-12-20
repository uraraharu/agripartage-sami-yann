package fr.lns.agripartage.web.categorie;

import fr.lns.agripartage.api.categorie.TarifDTO;

import java.math.BigDecimal;

/** Modèle de formulaire Thymeleaf pour l'ajout d'un tarif annuel (RG18). L'API contrôle les valeurs. */
public class FormulaireTarif {

    private Integer annee;
    private BigDecimal prixUnitaire;

    public TarifDTO versDto() {
        return new TarifDTO(annee, prixUnitaire);
    }

    public Integer getAnnee() {
        return annee;
    }

    public void setAnnee(Integer annee) {
        this.annee = annee;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public void setPrixUnitaire(BigDecimal prixUnitaire) {
        this.prixUnitaire = prixUnitaire;
    }
}
