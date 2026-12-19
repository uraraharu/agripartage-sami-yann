/**
 * Socle de la couche web (tâche W1) : client HTTP commun vers l'API REST, traduction des erreurs
 * {@code ErreurReponse} en messages affichables, page d'erreur et accueil.
 * <p>
 * Les écrans de chaque feature ({@code fr.lns.agripartage.web.<feature>}) ne parlent qu'à l'API, via le
 * {@link org.springframework.web.client.RestClient} fourni par {@link fr.lns.agripartage.web.commun.ClientApiConfiguration}.
 */
package fr.lns.agripartage.web.commun;
