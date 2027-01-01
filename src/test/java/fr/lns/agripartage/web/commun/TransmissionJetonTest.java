package fr.lns.agripartage.web.commun;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest
@Import(ClientApiConfiguration.class)
class TransmissionJetonTest {

    private static final UtilisateurConnecte PAUL = new UtilisateurConnecte("paul", null, "S01", "le-jeton");

    @Autowired
    private RestClient client;

    @Autowired
    private MockRestServiceServer serveur;

    @AfterEach
    void deconnecter() {
        SecurityContextHolder.clearContext();
    }

    private static void connecter() {
        SecurityContextHolder.getContext()
                .setAuthentication(UsernamePasswordAuthenticationToken.authenticated(PAUL, null, List.of()));
    }

    @Test
    @DisplayName("utilisateur connecté : son jeton accompagne chaque appel, sauf la connexion")
    void connecte_jetonTransmis() {
        connecter();
        serveur.expect(requestTo("http://api.test/api/salaries"))
                .andExpect(header("Authorization", "Bearer le-jeton")).andRespond(withSuccess());
        serveur.expect(requestTo("http://api.test/api/connexion"))
                .andExpect(headerDoesNotExist("Authorization")).andRespond(withSuccess());

        client.get().uri("/api/salaries").retrieve().toBodilessEntity();
        client.post().uri("/api/connexion").retrieve().toBodilessEntity();

        serveur.verify();
    }

    @Test
    @DisplayName("personne de connecté : aucun en-tête")
    void anonyme_sansJeton() {
        serveur.expect(requestTo("http://api.test/api/salaries"))
                .andExpect(headerDoesNotExist("Authorization")).andRespond(withSuccess());

        client.get().uri("/api/salaries").retrieve().toBodilessEntity();

        serveur.verify();
    }

    @Test
    @DisplayName("401 de l'API : NonAuthentifieException, que les formulaires n'attrapent pas")
    void reponse401_nonAuthentifie() {
        serveur.expect(requestTo("http://api.test/api/salaries"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statut\":401,\"message\":\"Connexion requise\"}"));

        assertThatThrownBy(() -> client.get().uri("/api/salaries").retrieve().toBodilessEntity())
                .isInstanceOf(NonAuthentifieException.class)
                .isNotInstanceOf(ErreurApiException.class)
                .hasMessage("Connexion requise");
    }

    @Test
    @DisplayName("le jeton n'apparaît pas dans toString")
    void toString_sansJeton() {
        assertThat(PAUL.toString()).contains("paul").doesNotContain("le-jeton");
    }
}
