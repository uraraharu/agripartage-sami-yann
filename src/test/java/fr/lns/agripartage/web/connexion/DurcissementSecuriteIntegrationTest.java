package fr.lns.agripartage.web.connexion;

import fr.lns.agripartage.api.compte.CompteDTO;
import fr.lns.agripartage.api.compte.CompteService;
import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.salarie.SalarieRepository;
import fr.lns.agripartage.web.commun.Navigateur;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.TestSocketUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests d'intégration du durcissement (tâche S4) : en-têtes de sécurité, cookies et session, page 403,
 * absence de détails techniques dans les erreurs, limite d'essais par identifiant + IP et changement de mot de passe.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
class DurcissementSecuriteIntegrationTest {

    private static final int PORT = TestSocketUtils.findAvailableTcpPort();

    @Autowired
    private SalarieRepository salaries;

    @Autowired
    private CompteService comptes;

    @DynamicPropertySource
    static void adresse(DynamicPropertyRegistry proprietes) {
        proprietes.add("spring.datasource.url", () -> "jdbc:h2:mem:durcissementtest;DB_CLOSE_DELAY=-1");
        proprietes.add("server.port", () -> PORT);
        proprietes.add("agripartage.api.url", () -> "http://localhost:" + PORT);
    }

    @Test
    @DisplayName("en-têtes de sécurité présents sur les écrans et l'API ; HSTS uniquement en HTTPS")
    void entetesDeSecurite() throws Exception {
        Navigateur nav = new Navigateur(PORT);
        HttpResponse<String> page = nav.ouvrir("/connexion");

        assertThat(page.statusCode()).isEqualTo(200);
        assertThat(page.headers().firstValue("Content-Security-Policy"))
                .hasValueSatisfying(csp -> assertThat(csp)
                        .contains("default-src 'self'", "script-src 'self'", "frame-ancestors 'none'", "object-src 'none'"));
        assertThat(page.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
        assertThat(page.headers().firstValue("X-Frame-Options")).contains("DENY");
        assertThat(page.headers().firstValue("Referrer-Policy")).contains("same-origin");
        assertThat(page.headers().firstValue("Permissions-Policy")).isPresent();
        assertThat(page.headers().firstValue("Strict-Transport-Security"))
                .as("pas de HSTS en HTTP simple").isEmpty();

        assertThat(nav.ouvrir("/js/confirmation.js").statusCode()).isEqualTo(200);

        HttpClient brut = HttpClient.newHttpClient();
        HttpResponse<String> enHttps = brut.send(HttpRequest.newBuilder(URI.create("http://localhost:" + PORT + "/connexion"))
                .header("X-Forwarded-Proto", "https")
                .GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(enHttps.headers().firstValue("Strict-Transport-Security"))
                .hasValueSatisfying(hsts -> assertThat(hsts).contains("max-age=31536000"));

        HttpResponse<String> api = nav.appelerApi("/api/salaries", null);
        assertThat(api.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
        assertThat(api.headers().firstValue("Referrer-Policy")).contains("no-referrer");
    }

    @Test
    @DisplayName("cookie de session HttpOnly + SameSite=Lax et renouvellement de session à la connexion")
    void sessionEtCookie() {
        Navigateur nav = new Navigateur(PORT);
        HttpResponse<String> avant = nav.ouvrir("/connexion");
        String cookieAvant = avant.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("JSESSIONID=")).findFirst().orElse("");

        HttpResponse<String> connexion = nav.connecter(Navigateur.ADMIN, Navigateur.MOT_DE_PASSE_ADMIN);
        String cookieApres = connexion.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("JSESSIONID=")).findFirst().orElse("");

        assertThat(cookieApres).contains("HttpOnly").containsIgnoringCase("SameSite=Lax");
        assertThat(cookieApres).isNotEqualTo(cookieAvant);
    }

    @Test
    @DisplayName("page 403 dédiée pour un rôle non autorisé, sans détail technique")
    void page403SansDetailTechnique() {
        salaries.save(new Salarie("S90", "Durand", "Luc", Poste.CHAUFFEUR_MECANICIEN));
        comptes.creer(new CompteDTO(null, "luc.durand", "mot-de-passe-luc-90", null, "S90", Role.MECANICIEN));

        Navigateur nav = new Navigateur(PORT);
        nav.connecter("luc.durand", "mot-de-passe-luc-90");

        HttpResponse<String> interdit = nav.ouvrir("/factures");
        assertThat(interdit.statusCode()).isEqualTo(403);
        assertThat(interdit.body())
                .contains("Accès refusé")
                .doesNotContain("Whitelabel", "Exception", "org.springframework", "Stacktrace");
    }

    @Test
    @DisplayName("limite d'essais : 5 échecs bloquent l'IP et l'identifiant (429 API et ?bloque web), pas une autre IP")
    void limiteEssaisConnexion() throws Exception {
        HttpClient brut = HttpClient.newHttpClient();
        String corpsFaux = "{\"identifiant\":\"cible.bruteforce\",\"motDePasse\":\"faux-mot-de-passe\"}";

        for (int i = 0; i < 5; i++) {
            HttpResponse<String> echec = posterConnexionAvecIp(brut, corpsFaux, "203.0.113.10");
            assertThat(echec.statusCode()).isEqualTo(401);
        }

        HttpResponse<String> sixieme = posterConnexionAvecIp(brut, corpsFaux, "203.0.113.10");
        assertThat(sixieme.statusCode()).isEqualTo(429);
        assertThat(sixieme.headers().firstValue("Retry-After")).isPresent();
        assertThat(sixieme.body()).contains("Trop de tentatives");

        HttpResponse<String> autreIp = posterConnexionAvecIp(brut, corpsFaux, "203.0.113.20");
        assertThat(autreIp.statusCode()).isEqualTo(401);

        Navigateur navWeb = new Navigateur(PORT);
        for (int i = 0; i < 5; i++) {
            HttpResponse<String> r = navWeb.connecter("cible.web", "faux-mot-de-passe");
            assertThat(r.headers().firstValue("Location")).hasValueSatisfying(loc -> assertThat(loc).endsWith("/connexion?erreur"));
        }
        HttpResponse<String> bloqueWeb = navWeb.connecter("cible.web", "faux-mot-de-passe");
        assertThat(bloqueWeb.headers().firstValue("Location"))
                .hasValueSatisfying(loc -> assertThat(loc).endsWith("/connexion?bloque"));
        assertThat(navWeb.ouvrir("/connexion?bloque").body()).contains("Trop de tentatives");
    }

    @Test
    @DisplayName("changement de mot de passe de bout en bout par un utilisateur non administrateur")
    void changementMotDePasseComplet() {
        salaries.save(new Salarie("S91", "Petit", "Nina", Poste.CHAUFFEUR_MECANICIEN));
        comptes.creer(new CompteDTO(null, "nina.petit", "ancien-mot-de-passe-91", null, "S91", Role.MECANICIEN));

        Navigateur nav = new Navigateur(PORT);
        nav.connecter("nina.petit", "ancien-mot-de-passe-91");

        HttpResponse<String> formulaire = nav.ouvrir("/mon-compte/mot-de-passe");
        assertThat(formulaire.statusCode()).isEqualTo(200);
        assertThat(formulaire.body()).contains("Changer de mot de passe");

        HttpResponse<String> changement = nav.posterFormulaire("/mon-compte/mot-de-passe", "/mon-compte/mot-de-passe",
                "motDePasseActuel=ancien-mot-de-passe-91&nouveauMotDePasse=nouveau-mot-de-passe-91&confirmationMotDePasse=nouveau-mot-de-passe-91");
        assertThat(changement.statusCode()).isEqualTo(302);
        assertThat(changement.headers().firstValue("Location"))
                .hasValueSatisfying(loc -> assertThat(loc).endsWith("/mon-compte/mot-de-passe"));

        Navigateur nouveauNav = new Navigateur(PORT);
        assertThat(nouveauNav.connecter("nina.petit", "ancien-mot-de-passe-91").headers().firstValue("Location"))
                .hasValueSatisfying(loc -> assertThat(loc).endsWith("/connexion?erreur"));
        assertThat(nouveauNav.connecter("nina.petit", "nouveau-mot-de-passe-91").headers().firstValue("Location"))
                .hasValueSatisfying(loc -> assertThat(loc).endsWith("/"));
    }

    private static HttpResponse<String> posterConnexionAvecIp(HttpClient client, String json, String ip)
            throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + PORT + "/api/connexion"))
                .header("Content-Type", "application/json")
                .header("X-Forwarded-For", ip)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build(), HttpResponse.BodyHandlers.ofString());
    }
}
