package fr.lns.agripartage.web.commun;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Navigateur minimal des tests d'intégration : garde les cookies, ne suit pas les redirections. */
public class Navigateur {

    public static final String ADMIN = "admin";
    /** Voir src/test/resources/application.properties. */
    public static final String MOT_DE_PASSE_ADMIN = "mot-de-passe-de-test";
    private static final Pattern CHAMP_CSRF = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");

    private final String racine;
    private final HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

    public Navigateur(int port) {
        this.racine = "http://localhost:" + port;
    }

    public HttpResponse<String> ouvrir(String chemin) {
        return envoyer(requete(chemin).header("Accept", "text/html").GET());
    }

    public HttpResponse<String> appelerApi(String chemin, String jeton) {
        HttpRequest.Builder requete = requete(chemin).header("Accept", "application/json").GET();
        return envoyer(jeton == null ? requete : requete.header("Authorization", "Bearer " + jeton));
    }

    public HttpResponse<String> posterJson(String chemin, String json, String jeton) {
        HttpRequest.Builder requete = requete(chemin).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        return envoyer(jeton == null ? requete : requete.header("Authorization", "Bearer " + jeton));
    }

    /** Envoie un formulaire avec le jeton CSRF lu dans la page indiquée. */
    public HttpResponse<String> posterFormulaire(String page, String chemin, String champs) {
        Matcher csrf = CHAMP_CSRF.matcher(ouvrir(page).body());
        if (!csrf.find()) {
            throw new IllegalStateException("Aucun champ _csrf dans " + page);
        }
        return posterSansCsrf(chemin, champs + "&_csrf=" + URLEncoder.encode(csrf.group(1), StandardCharsets.UTF_8));
    }

    public HttpResponse<String> posterSansCsrf(String chemin, String champs) {
        return envoyer(requete(chemin).header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(champs)));
    }

    public HttpResponse<String> connecter(String identifiant, String motDePasse) {
        return posterFormulaire("/connexion", "/connexion",
                "identifiant=" + identifiant + "&motDePasse=" + motDePasse);
    }

    public String obtenirJeton() {
        String reponse = posterJson("/api/connexion", "{\"identifiant\":\"" + ADMIN + "\",\"motDePasse\":\""
                + MOT_DE_PASSE_ADMIN + "\"}", null).body();
        return reponse.replaceFirst(".*\"jeton\":\"([^\"]+)\".*", "$1");
    }

    private HttpRequest.Builder requete(String chemin) {
        return HttpRequest.newBuilder(URI.create(racine + chemin));
    }

    private HttpResponse<String> envoyer(HttpRequest.Builder requete) {
        try {
            return client.send(requete.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IllegalStateException("Serveur de test injoignable", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Test interrompu", e);
        }
    }
}
