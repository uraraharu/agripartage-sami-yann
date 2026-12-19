package fr.lns.agripartage.web.commun;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Page d'erreur de Spring Boot ({@code templates/error.html}) dans un vrai serveur : elle n'est servie que
 * par le renvoi interne vers {@code /error}, que MockMvc ne simule pas.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PageErreurIntegrationTest {

    @Autowired
    private TestRestTemplate client;

    private ResponseEntity<String> demander(String url, MediaType accepte) {
        HttpHeaders entetes = new HttpHeaders();
        entetes.setAccept(List.of(accepte));
        return client.exchange(url, HttpMethod.GET, new HttpEntity<>(entetes), String.class);
    }

    @Test
    @DisplayName("Navigateur, adresse inconnue : page 404 dans la mise en page, pas la page Whitelabel")
    void adresseInconnue_navigateur_page404() {
        ResponseEntity<String> reponse = demander("/page-qui-n-existe-pas", MediaType.TEXT_HTML);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(reponse.getBody())
                .contains("Page introuvable")
                .contains("Navigation principale")
                .contains("/css/agripartage.css")
                .doesNotContain("Whitelabel")
                .doesNotContain("No static resource");
    }

    @Test
    @DisplayName("Client de l'API, adresse inconnue : toujours du JSON, jamais la page HTML")
    void adresseInconnue_clientApi_json() {
        ResponseEntity<String> reponse = demander("/api/inconnu", MediaType.APPLICATION_JSON);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(reponse.getHeaders().getContentType()).isNotNull();
        assertThat(reponse.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_JSON)).isTrue();
        assertThat(reponse.getBody()).doesNotContain("<html");
    }

    @Test
    @DisplayName("API, identifiant illisible : réponse JSON de l'API, non captée par le gestionnaire des écrans")
    void apiParametreIllisible_pasDePageHtml() {
        ResponseEntity<String> reponse = demander("/api/categories/abc", MediaType.APPLICATION_JSON);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(reponse.getBody()).doesNotContain("<html").doesNotContain("Adresse invalide");
    }
}
