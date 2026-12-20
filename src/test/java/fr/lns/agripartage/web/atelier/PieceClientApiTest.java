package fr.lns.agripartage.web.atelier;

import fr.lns.agripartage.api.piece.PieceDTO;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(PieceClientApi.class)
@Import(ClientApiConfiguration.class)
class PieceClientApiTest {

    private static final String JSON_FILT_01 = """
            {"refFournisseur":"FILT-01","libelle":"Filtre à huile","prixUnitaire":15.00,"quantiteStock":12}""";

    @Autowired
    private PieceClientApi client;

    @Autowired
    private MockRestServiceServer serveur;

    @Test
    @DisplayName("Liste, lecture, création, modification, réapprovisionnement et suppression d'une pièce")
    void cycleCompletPiece() {
        serveur.expect(requestTo("http://api.test/api/pieces"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + JSON_FILT_01 + "]", MediaType.APPLICATION_JSON));
        assertThat(client.lister()).hasSize(1);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/pieces/FILT-01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(JSON_FILT_01, MediaType.APPLICATION_JSON));
        assertThat(client.trouver("FILT-01").libelle()).isEqualTo("Filtre à huile");
        serveur.verify();
        serveur.reset();

        PieceDTO dto = new PieceDTO("FILT-01", "Filtre à huile", new BigDecimal("15.00"), 12);
        serveur.expect(requestTo("http://api.test/api/pieces"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(JSON_FILT_01, MediaType.APPLICATION_JSON));
        assertThat(client.creer(dto).quantiteStock()).isEqualTo(12);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/pieces/FILT-01"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(JSON_FILT_01, MediaType.APPLICATION_JSON));
        assertThat(client.modifier("FILT-01", dto).prixUnitaire()).isEqualByComparingTo("15.00");
        serveur.verify();
        serveur.reset();

        String jsonReappro = """
                {"refFournisseur":"FILT-01","libelle":"Filtre à huile","prixUnitaire":15.00,"quantiteStock":17}""";
        serveur.expect(requestTo("http://api.test/api/pieces/FILT-01/reapprovisionner?quantite=5"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(jsonReappro, MediaType.APPLICATION_JSON));
        assertThat(client.reapprovisionner("FILT-01", 5).quantiteStock()).isEqualTo(17);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/pieces/FILT-01"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());
        client.supprimer("FILT-01");
        serveur.verify();
    }

    @Test
    @DisplayName("Traduit les erreurs métier de réapprovisionnement en ErreurApiException")
    void erreurReapprovisionnement() {
        String erreurJson = """
                {"statut":400,"erreur":"Requête invalide","message":"La quantité réapprovisionnée doit être strictement positive",
                 "chemin":"/api/pieces/FILT-01/reapprovisionner","horodatage":"2026-04-10T10:00:00Z"}""";
        serveur.expect(requestTo("http://api.test/api/pieces/FILT-01/reapprovisionner?quantite=0"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON).body(erreurJson));

        assertThatThrownBy(() -> client.reapprovisionner("FILT-01", 0))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("La quantité réapprovisionnée doit être strictement positive");
        serveur.verify();
    }
}
