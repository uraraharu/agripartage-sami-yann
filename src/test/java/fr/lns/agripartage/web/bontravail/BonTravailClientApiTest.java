package fr.lns.agripartage.web.bontravail;

import fr.lns.agripartage.web.commun.ClientApiConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(BonTravailClientApi.class)
@Import(ClientApiConfiguration.class)
class BonTravailClientApiTest {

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
}
