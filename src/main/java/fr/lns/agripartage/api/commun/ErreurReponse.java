package fr.lns.agripartage.api.commun;

/** Corps JSON renvoyé en cas d'erreur : statut HTTP et message lisible. */
public record ErreurReponse(int statut, String message) {
}
