package fr.lns.agripartage.salarie;

import java.time.LocalDate;

/** Représentation d'un salarié renvoyée par l'API, avec son aptitude à conduire (RG37). */
public record SalarieReponse(
        String matricule,
        String nom,
        String prenom,
        Poste poste,
        LocalDate dateEmbauche,
        boolean peutConduire) {

    public static SalarieReponse depuis(Salarie salarie) {
        return new SalarieReponse(
                salarie.getMatricule(),
                salarie.getNom(),
                salarie.getPrenom(),
                salarie.getPoste(),
                salarie.getDateEmbauche(),
                salarie.peutConduire());
    }
}
