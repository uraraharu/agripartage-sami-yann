package fr.lns.agripartage.salarie;

import java.time.LocalDate;

/** Données reçues pour créer un salarié ; la date d'embauche est facultative. */
public record SalarieCreation(String matricule, String nom, String prenom, Poste poste, LocalDate dateEmbauche) {
}
