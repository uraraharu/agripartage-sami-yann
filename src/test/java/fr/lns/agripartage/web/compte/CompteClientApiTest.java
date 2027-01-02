package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.api.compte.CompteDTO;
import fr.lns.agripartage.api.compte.Role;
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
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.client.MockRestServiceServer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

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

    @Test
    @DisplayName("lister envoie GET /api/comptes")
    void lister_nominal() {
        serveur.expect(requestTo("http://api.test/api/comptes"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [{"id":1,"identifiant":"admin","role":"ADMINISTRATEUR"},
                         {"id":2,"identifiant":"paul","matriculeSalarie":"S02","role":"MECANICIEN"}]
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.lister()).containsExactly(
                new CompteDTO(1, "admin", null, null, null, Role.ADMINISTRATEUR),
                new CompteDTO(2, "paul", null, null, "S02", Role.MECANICIEN));
    }

    @Test
    @DisplayName("creer envoie POST /api/comptes avec le mot de passe, que CompteDTO ne sérialise pas")
    void creer_envoieMotDePasse() {
        serveur.expect(requestTo("http://api.test/api/comptes"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {"motDePasse":"tracteur-bleu-42","idPersonne":null,
                         "matriculeSalarie":"S02","role":"MECANICIEN"}
                        """, JsonCompareMode.STRICT))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":2,\"identifiant\":\"paul\",\"matriculeSalarie\":\"S02\",\"role\":\"MECANICIEN\"}"));

        CompteDTO cree = client.creer(new CreationCompte("tracteur-bleu-42", null, "S02", Role.MECANICIEN));

        assertThat(cree).isEqualTo(new CompteDTO(2, "paul", null, null, "S02", Role.MECANICIEN));
    }

    @Test
    @DisplayName("creer : conflit 409 traduit en ErreurApiException avec le message de l'API")
    void creer_conflit() {
        serveur.expect(requestTo("http://api.test/api/comptes"))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statut\":409,\"message\":\"Ce salarié a déjà un compte\"}"));

        assertThatThrownBy(() -> client.creer(
                new CreationCompte("tracteur-bleu-42", null, "S02", Role.MECANICIEN)))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("Ce salarié a déjà un compte");
    }

    @Test
    @DisplayName("trouver envoie GET /api/comptes/{id}")
    void trouver_nominal() {
        serveur.expect(requestTo("http://api.test/api/comptes/2")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        "{\"id\":2,\"identifiant\":\"paul\",\"role\":\"MECANICIEN\",\"motDePasseProvisoire\":true}",
                        MediaType.APPLICATION_JSON));

        assertThat(client.trouver(2)).isEqualTo(new CompteDTO(2, "paul", null, null, null, Role.MECANICIEN, true));
    }

    @Test
    @DisplayName("reinitialiserMotDePasse envoie PUT /api/comptes/{id}/mot-de-passe")
    void reinitialiserMotDePasse_nominal() {
        serveur.expect(requestTo("http://api.test/api/comptes/2/mot-de-passe")).andExpect(method(HttpMethod.PUT))
                .andExpect(content().json("{\"nouveauMotDePasse\":\"provisoire-2027\"}", JsonCompareMode.STRICT))
                .andRespond(withNoContent());

        client.reinitialiserMotDePasse(2, "provisoire-2027");

        serveur.verify();
    }
}
