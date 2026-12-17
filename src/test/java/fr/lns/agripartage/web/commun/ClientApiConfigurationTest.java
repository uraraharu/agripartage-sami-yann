package fr.lns.agripartage.web.commun;

import fr.lns.agripartage.api.commun.ErreurReponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Client commun réel (URL de base des propriétés de test, traducteur d'erreurs) face à un serveur simulé. */
@RestClientTest
@Import(ClientApiConfiguration.class)
class ClientApiConfigurationTest {

    @Autowired
    private RestClient clientApi;

    @Autowired
    private MockRestServiceServer serveur;

    @Test
    @DisplayName("Un chemin relatif est appelé sur l'URL agripartage.api.url")
    void appel_cheminRelatif_prefixeParLUrlDeLApi() {
        serveur.expect(requestTo("http://api.test/api/categories/3"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"statut\":200,\"message\":\"ok\"}", MediaType.APPLICATION_JSON));

        ErreurReponse corps = clientApi.get().uri("/api/categories/{id}", 3).retrieve().body(ErreurReponse.class);

        assertThat(corps).isEqualTo(new ErreurReponse(200, "ok"));
        serveur.verify();
    }

    @Test
    @DisplayName("Une réponse 409 de l'API devient une ErreurApiException avec son message")
    void appel_reponse409_traduite() {
        serveur.expect(requestTo("http://api.test/api/reservations/5/confirmation"))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statut\":409,\"message\":\"Une réservation confirmée chevauche cette période\"}"));

        assertThatThrownBy(() -> clientApi.post().uri("/api/reservations/5/confirmation").retrieve().toBodilessEntity())
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("Une réservation confirmée chevauche cette période")
                .extracting("statut").isEqualTo(409);
    }

    @Test
    @DisplayName("Une réponse 500 de l'API devient une ErreurApiException au message générique")
    void appel_reponse500_messageGenerique() {
        serveur.expect(requestTo("http://api.test/api/factures"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> clientApi.get().uri("/api/factures").retrieve().body(String.class))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage(TraducteurErreursApi.MESSAGE_ERREUR_SERVEUR);
    }
}
