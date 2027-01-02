package fr.lns.agripartage.api.compte;

/**
 * Corps de {@code PUT /api/comptes/{id}/mot-de-passe}, réservé à l'administrateur.
 * {@link #toString()} n'affiche jamais le mot de passe.
 */
public record ReinitialisationMotDePasseDTO(String nouveauMotDePasse) {

    @Override
    public String toString() {
        return "ReinitialisationMotDePasseDTO[***]";
    }
}
