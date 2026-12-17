package fr.lns.agripartage.web.commun;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;

import java.net.URI;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TraducteurErreursApiTest {

    private final TraducteurErreursApi traducteur = new TraducteurErreursApi(new ObjectMapper());
    private final MockClientHttpRequest requete =
            new MockClientHttpRequest(HttpMethod.POST, URI.create("http://api.test/api/reservations"));

    private static MockClientHttpResponse reponse(HttpStatus statut, String corps) {
        return new MockClientHttpResponse(corps.getBytes(StandardCharsets.UTF_8), statut);
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 404, 409})
    @DisplayName("4xx : le message de l'ErreurReponse est repris tel quel, avec le statut")
    void handle_erreurClient_messageDeLApi(int statut) {
        String corps = "{\"statut\":" + statut + ",\"message\":\"Le matériel n'est pas disponible\"}";

        assertThatThrownBy(() -> traducteur.handle(requete, reponse(HttpStatus.valueOf(statut), corps)))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("Le matériel n'est pas disponible")
                .extracting("statut").isEqualTo(statut);
    }

    @Test
    @DisplayName("4xx sans corps : message générique avec le statut")
    void handle_erreurClientSansCorps_messageGenerique() {
        assertThatThrownBy(() -> traducteur.handle(requete, reponse(HttpStatus.NOT_FOUND, "")))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("Requête refusée par le service AgriPartage (statut 404)");
    }

    @ParameterizedTest
    @ValueSource(strings = {"<html>Erreur</html>", "{\"statut\":400}", "{\"statut\":400,\"message\":\" \"}"})
    @DisplayName("4xx avec un corps illisible ou sans message : message générique")
    void handle_erreurClientCorpsIllisible_messageGenerique(String corps) {
        assertThatThrownBy(() -> traducteur.handle(requete, reponse(HttpStatus.BAD_REQUEST, corps)))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("Requête refusée par le service AgriPartage (statut 400)");
    }

    @Test
    @DisplayName("5xx : message générique, le détail technique n'est jamais repris")
    void handle_erreurServeur_messageGeneriqueSansDetail() {
        String corps = "{\"statut\":500,\"message\":\"could not execute statement; SQL [insert into ...]\"}";

        assertThatThrownBy(() -> traducteur.handle(requete, reponse(HttpStatus.INTERNAL_SERVER_ERROR, corps)))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage(TraducteurErreursApi.MESSAGE_ERREUR_SERVEUR)
                .extracting("statut").isEqualTo(500);
    }

    @Test
    @DisplayName("Le lecteur JSON est obligatoire")
    void constructeur_sansLecteur_refuse() {
        assertThatThrownBy(() -> new TraducteurErreursApi(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Le lecteur JSON est obligatoire");
    }
}
