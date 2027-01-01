package fr.lns.agripartage.web.commun;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.TestSocketUtils;

import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Page d'erreur de Spring Boot ({@code templates/error.html}) dans un vrai serveur : elle n'est servie que
 * par le renvoi interne vers {@code /error}, que MockMvc ne simule pas. Les demandes sont faites une fois connecté.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
class PageErreurIntegrationTest {

    private static final int PORT = TestSocketUtils.findAvailableTcpPort();

    private final Navigateur navigateur = new Navigateur(PORT);
    private String jeton;

    @DynamicPropertySource
    static void adresse(DynamicPropertyRegistry proprietes) {
        proprietes.add("spring.datasource.url", () -> "jdbc:h2:mem:pageerreurintegrationtest;DB_CLOSE_DELAY=-1");
        proprietes.add("server.port", () -> PORT);
        proprietes.add("agripartage.api.url", () -> "http://localhost:" + PORT);
    }

    @BeforeEach
    void connecter() {
        navigateur.connecter(Navigateur.ADMIN, Navigateur.MOT_DE_PASSE_ADMIN);
        jeton = navigateur.obtenirJeton();
    }

    @Test
    @DisplayName("Navigateur, adresse inconnue : page 404 dans la mise en page, pas la page Whitelabel")
    void adresseInconnue_navigateur_page404() {
        HttpResponse<String> reponse = navigateur.ouvrir("/page-qui-n-existe-pas");

        assertThat(reponse.statusCode()).isEqualTo(404);
        assertThat(reponse.body())
                .contains("Page introuvable")
                .contains("Navigation principale")
                .contains("Se déconnecter")
                .contains("/css/agripartage.css")
                .doesNotContain("Whitelabel")
                .doesNotContain("No static resource");
    }

    @Test
    @DisplayName("Client de l'API, adresse inconnue : toujours du JSON, jamais la page HTML")
    void adresseInconnue_clientApi_json() {
        HttpResponse<String> reponse = navigateur.appelerApi("/api/inconnu", jeton);

        assertThat(reponse.statusCode()).isEqualTo(404);
        assertThat(reponse.headers().firstValue("Content-Type")).hasValueSatisfying(
                type -> assertThat(type).startsWith("application/json"));
        assertThat(reponse.body()).doesNotContain("<html");
    }

    @Test
    @DisplayName("API, identifiant illisible : réponse JSON de l'API, non captée par le gestionnaire des écrans")
    void apiParametreIllisible_pasDePageHtml() {
        HttpResponse<String> reponse = navigateur.appelerApi("/api/categories/abc", jeton);

        assertThat(reponse.statusCode()).isEqualTo(400);
        assertThat(reponse.body()).doesNotContain("<html").doesNotContain("Adresse invalide");
    }
}
