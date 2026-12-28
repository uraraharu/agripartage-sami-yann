package fr.lns.agripartage.web.bontravail;

import fr.lns.agripartage.api.bontravail.BonTravailDTO;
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

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(BonTravailClientApi.class)
@Import(ClientApiConfiguration.class)
class BonTravailClientApiTest {

    private static final String JSON_0412 = "{\"numBon\":\"0412\",\"dateBon\":\"2026-08-14\",\"quantiteRealisee\":18.5,"
            + "\"numInventaireMateriel\":\"MOI-01\",\"idRedacteur\":2,\"compteurDepart\":2323.0,"
            + "\"compteurRetour\":2337.5,\"heuresMoteur\":14.5,\"montantHT\":2553.00}";

    @Autowired
    private BonTravailClientApi client;

    @Autowired
    private MockRestServiceServer serveur;

    @Test
    @DisplayName("trouver : GET /api/bons-travail/{numBon}")
    void trouver() {
        serveur.expect(requestTo("http://api.test/api/bons-travail/0412"))
                .andRespond(withSuccess("{\"numBon\":\"0412\",\"dateBon\":\"2026-08-14\",\"quantiteRealisee\":18.5,"
                        + "\"numInventaireMateriel\":\"MOI-01\",\"montantHT\":2553.00,\"numFacture\":\"2026-0214\"}",
                        MediaType.APPLICATION_JSON));

        var bon = client.trouver("0412");

        assertThat(bon.numInventaireMateriel()).isEqualTo("MOI-01");
        assertThat(bon.montantHT()).isEqualByComparingTo("2553.00");
    }

    @Test
    @DisplayName("lister : GET /api/bons-travail, avec le filtre matériel seulement s'il est renseigné")
    void lister_avecEtSansFiltre() {
        serveur.expect(requestTo("http://api.test/api/bons-travail"))
                .andRespond(withSuccess("[" + JSON_0412 + "]", MediaType.APPLICATION_JSON));
        serveur.expect(requestTo("http://api.test/api/bons-travail?numInventaire=MOI-01"))
                .andRespond(withSuccess("[" + JSON_0412 + "]", MediaType.APPLICATION_JSON));

        assertThat(client.lister(" ")).extracting(BonTravailDTO::numBon).containsExactly("0412");
        assertThat(client.lister("MOI-01")).hasSize(1);
        serveur.verify();
    }

    @Test
    @DisplayName("creer, modifier et supprimer : POST, PUT et DELETE avec le bon en JSON")
    void creer_modifier_supprimer() {
        BonTravailDTO entree = new BonTravailDTO("0412", LocalDate.of(2026, 8, 14), new BigDecimal("18.5"), null,
                null, new BigDecimal("2323.0"), new BigDecimal("2337.5"), "MOI-01", 2, null, "S01",
                new BigDecimal("12.00"), null, null, null);
        serveur.expect(requestTo("http://api.test/api/bons-travail"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.matriculeChauffeur").value("S01"))
                .andExpect(jsonPath("$.dateBon").value("2026-08-14"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(JSON_0412));
        serveur.expect(requestTo("http://api.test/api/bons-travail/0412"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.compteurRetour").value(2337.5))
                .andRespond(withSuccess(JSON_0412, MediaType.APPLICATION_JSON));
        serveur.expect(requestTo("http://api.test/api/bons-travail/0412"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());

        assertThat(client.creer(entree).heuresMoteur()).isEqualByComparingTo("14.5");
        client.modifier("0412", entree);
        client.supprimer("0412");
        serveur.verify();
    }

    @Test
    @DisplayName("un refus 400 de l'API (heures chauffeur > heures moteur, RG35) devient une ErreurApiException")
    void creer_refus_traduit() {
        serveur.expect(requestTo("http://api.test/api/bons-travail"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statut\":400,\"message\":\"Les heures du chauffeur (16.00 h) ne doivent pas dépasser"
                                + " les heures moteur du bon (14.5 h) (RG35)\"}"));

        assertThatThrownBy(() -> client.creer(new BonTravailDTO("0412", null, null, null, null, null, null,
                "MOI-01", 2, null, null, null, null, null, null)))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("Les heures du chauffeur (16.00 h) ne doivent pas dépasser les heures moteur du bon (14.5 h) (RG35)")
                .extracting("statut").isEqualTo(400);
        serveur.verify();
    }
}
