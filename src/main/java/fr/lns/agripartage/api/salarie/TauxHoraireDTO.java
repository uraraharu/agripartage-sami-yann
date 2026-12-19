package fr.lns.agripartage.api.salarie;

import java.math.BigDecimal;

/**
 * Représentation d'un taux horaire annuel d'un salarié échangée par l'API, en entrée comme en sortie.
 * Aucune validation ici : c'est {@link TauxHoraire} qui contrôle les valeurs (RG36).
 */
public record TauxHoraireDTO(Integer annee, BigDecimal tauxHoraire) {

    public static TauxHoraireDTO depuis(TauxHoraire taux) {
        return new TauxHoraireDTO(taux.getAnnee(), taux.getTauxHoraire());
    }
}
