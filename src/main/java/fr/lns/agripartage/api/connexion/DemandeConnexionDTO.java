package fr.lns.agripartage.api.connexion;

/** Corps de {@code POST /api/connexion}. */
public record DemandeConnexionDTO(String identifiant, String motDePasse) {

    /** Sans le mot de passe, pour qu'il n'arrive jamais dans un journal. */
    @Override
    public String toString() {
        return "DemandeConnexionDTO[identifiant=" + identifiant + "]";
    }
}
