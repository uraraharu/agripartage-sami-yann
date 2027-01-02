package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.web.commun.ClientApiConfiguration;
import fr.lns.agripartage.web.commun.ErreurApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

@RestClientTest(CompteClientApi.class)
@Import(ClientApiConfiguration.class)
class CompteClientApiTest {

    @Autowired
    private CompteClientApi client;

    @Autowired
    private MockRestServiceServer serveur;

    @Test
    @DisplayName("changerMotDePasse envoie PUT /api/comptes/moi/mot-de-passe")
    void changerMotDePasse_nominal() {
        serveur.expect(requestTo("http://api.test/api/comptes/moi/mot-de-passe"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {"motDePasseActuel":"ancien-mot-de-passe","nouveauMotDePasse":"nouveau-mot-de-passe"}
                        """))
                .andRespond(withNoContent());

        client.changerMotDePasse("ancien-mot-de-passe", "nouveau-mot-de-passe");

        serveur.verify();
    }

    @Test
    @DisplayName("changerMotDePasse : erreur 400 traduite en ErreurApiException avec le message de l'API")
    void changerMotDePasse_erreur400() {
        serveur.expect(requestTo("http://api.test/api/comptes/moi/mot-de-passe"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statut\":400,\"message\":\"Le mot de passe actuel est incorrect\"}"));

        assertThatThrownBy(() -> client.changerMotDePasse("faux", "nouveau-mot-de-passe"))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("Le mot de passe actuel est incorrect");
    }
}
