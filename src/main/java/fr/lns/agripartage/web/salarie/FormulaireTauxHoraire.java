package fr.lns.agripartage.web.salarie;

import fr.lns.agripartage.api.salarie.TauxHoraireDTO;

import java.math.BigDecimal;

/** Modèle de formulaire Thymeleaf pour l'ajout ou la correction d'un taux horaire annuel (RG36). */
public class FormulaireTauxHoraire {

    private Integer annee;
    private BigDecimal tauxHoraire;

    public static FormulaireTauxHoraire depuis(TauxHoraireDTO dto) {
        FormulaireTauxHoraire f = new FormulaireTauxHoraire();
        f.setAnnee(dto.annee());
        f.setTauxHoraire(dto.tauxHoraire());
        return f;
    }

    public TauxHoraireDTO versDto() {
        return new TauxHoraireDTO(annee, tauxHoraire);
    }

    public Integer getAnnee() {
        return annee;
    }

    public void setAnnee(Integer annee) {
        this.annee = annee;
    }

    public BigDecimal getTauxHoraire() {
        return tauxHoraire;
    }

    public void setTauxHoraire(BigDecimal tauxHoraire) {
        this.tauxHoraire = tauxHoraire;
    }
}
