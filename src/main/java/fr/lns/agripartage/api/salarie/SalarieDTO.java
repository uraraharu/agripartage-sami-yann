package fr.lns.agripartage.api.salarie;

import java.time.LocalDate;

/**
 * Représentation d'un salarié échangée par l'API, en entrée comme en sortie.
 * {@code peutConduire} est calculé par l'entité (RG37) : renseigné en sortie, ignoré en entrée.
 * En modification, le matricule de l'URL fait foi (RG36).
 */
public record SalarieDTO(
        String matricule,
        String nom,
        String prenom,
        Poste poste,
        LocalDate dateEmbauche,
        boolean peutConduire) {

    public static SalarieDTO depuis(Salarie salarie) {
        return new SalarieDTO(
                salarie.getMatricule(),
                salarie.getNom(),
                salarie.getPrenom(),
                salarie.getPoste(),
                salarie.getDateEmbauche(),
                salarie.peutConduire());
    }
}
