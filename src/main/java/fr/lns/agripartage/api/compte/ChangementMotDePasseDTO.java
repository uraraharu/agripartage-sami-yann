package fr.lns.agripartage.api.compte;

/**
 * Corps de {@code PUT /api/comptes/moi/mot-de-passe} (S4).
 * {@link #toString()} n'affiche jamais les mots de passe.
 */
public record ChangementMotDePasseDTO(String motDePasseActuel, String nouveauMotDePasse) {

    @Override
    public String toString() {
        return "ChangementMotDePasseDTO[***]";
    }
}
