package fr.lns.agripartage.web.commun;

/**
 * Noms des attributs de modèle lus par le fragment {@code fragments/messages :: messages}.
 * <ul>
 *   <li>{@link #ERREUR} : message d'erreur de l'API, ajouté au modèle quand un formulaire est réaffiché ;</li>
 *   <li>{@link #SUCCES} : confirmation, ajoutée en attribut flash avant la redirection (POST → redirection → GET).</li>
 * </ul>
 */
public final class MessagesVue {

    public static final String ERREUR = "messageErreur";
    public static final String SUCCES = "messageSucces";

    private MessagesVue() {
    }
}
