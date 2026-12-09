package fr.lns.agripartage.salarie;

import java.time.LocalDate;

/** Données modifiables d'un salarié (le matricule est figé, RG36). */
public record SalarieModification(String nom, String prenom, Poste poste, LocalDate dateEmbauche) {
}
