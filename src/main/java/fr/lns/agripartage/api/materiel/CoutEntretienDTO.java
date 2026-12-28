package fr.lns.agripartage.api.materiel;

import java.math.BigDecimal;

/**
 * Coût d'entretien annuel d'un matériel (sortie seulement) : pièces et main-d'œuvre des interventions
 * de l'année ({@link Materiel#coutEntretien(int)}), au centime.
 */
public record CoutEntretienDTO(String numInventaire, int annee, BigDecimal montant) {
}
