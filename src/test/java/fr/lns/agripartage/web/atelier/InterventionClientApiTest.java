package fr.lns.agripartage.web.atelier;

import fr.lns.agripartage.api.intervention.InterventionDTO;
import fr.lns.agripartage.api.intervention.TypeIntervention;
import fr.lns.agripartage.api.intervention.UtilisationPieceDTO;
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
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(InterventionClientApi.class)
@Import(ClientApiConfiguration.class)
class InterventionClientApiTest {

    private static final String JSON_INT_01 = """
            {"numFicheAtelier":"INT-01","dateIntervention":"2026-04-10","type":"ENTRETIEN_PREVENTIF",
             "dureeHeures":2.5,"description":"Vidange moteur","numInventaireMateriel":"TRAC-01",
             "matriculeSalarie":"SAL-01","numBonTravail":null,"montantFranchise":null,
             "coutPieces":30.00,"coutMainOeuvre":62.50,"coutTotal":92.50}""";

    private static final String JSON_UTIL_01 = """
            {"refFournisseur":"FILT-01","libellePiece":"Filtre à huile","quantiteUtilisee":2,
             "prixUnitaireApplique":15.00,"sousTotal":30.00}""";

    @Autowired
    private InterventionClientApi client;

    @Autowired
    private MockRestServiceServer serveur;

    @Test
    @DisplayName("Liste, filtre matériel, lecture, création, modification et suppression d'intervention")
    void cycleCompletIntervention() {
        serveur.expect(requestTo("http://api.test/api/interventions"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + JSON_INT_01 + "]", MediaType.APPLICATION_JSON));
        assertThat(client.lister(null)).hasSize(1);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/interventions?numInventaire=TRAC-01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + JSON_INT_01 + "]", MediaType.APPLICATION_JSON));
        assertThat(client.lister("TRAC-01")).extracting(InterventionDTO::numFicheAtelier).containsExactly("INT-01");
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/interventions/INT-01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(JSON_INT_01, MediaType.APPLICATION_JSON));
        assertThat(client.trouver("INT-01").coutTotal()).isEqualByComparingTo("92.50");
        serveur.verify();
        serveur.reset();

        InterventionDTO dto = new InterventionDTO(
                "INT-01", LocalDate.of(2026, 4, 10), TypeIntervention.ENTRETIEN_PREVENTIF,
                new BigDecimal("2.5"), "Vidange moteur", "TRAC-01", "SAL-01",
                null, null, null, null, null);
        serveur.expect(requestTo("http://api.test/api/interventions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(JSON_INT_01, MediaType.APPLICATION_JSON));
        assertThat(client.creer(dto).numFicheAtelier()).isEqualTo("INT-01");
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/interventions/INT-01"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(JSON_INT_01, MediaType.APPLICATION_JSON));
        assertThat(client.modifier("INT-01", dto).type()).isEqualTo(TypeIntervention.ENTRETIEN_PREVENTIF);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/interventions/INT-01"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());
        client.supprimer("INT-01");
        serveur.verify();
    }

    @Test
    @DisplayName("Gestion des pièces consommées et traduction d'erreur stock insuffisant (409)")
    void piecesUtiliseesEtErreurStock() {
        serveur.expect(requestTo("http://api.test/api/interventions/INT-01/pieces"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + JSON_UTIL_01 + "]", MediaType.APPLICATION_JSON));
        assertThat(client.listerPieces("INT-01")).hasSize(1);
        serveur.verify();
        serveur.reset();

        UtilisationPieceDTO entree = new UtilisationPieceDTO("FILT-01", null, 2, null, null);
        serveur.expect(requestTo("http://api.test/api/interventions/INT-01/pieces"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(JSON_UTIL_01, MediaType.APPLICATION_JSON));
        assertThat(client.ajouterPiece("INT-01", entree).sousTotal()).isEqualByComparingTo("30.00");
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/interventions/INT-01/pieces/FILT-01"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(JSON_UTIL_01, MediaType.APPLICATION_JSON));
        assertThat(client.modifierQuantitePiece("INT-01", "FILT-01", entree).quantiteUtilisee()).isEqualTo(2);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/interventions/INT-01/pieces/FILT-01"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());
        client.retirerPiece("INT-01", "FILT-01");
        serveur.verify();
        serveur.reset();

        String erreurJson = """
                {"statut":409,"erreur":"Conflit","message":"Stock insuffisant pour la pièce FILT-01",
                 "chemin":"/api/interventions/INT-01/pieces","horodatage":"2026-04-10T10:00:00Z"}""";
        serveur.expect(requestTo("http://api.test/api/interventions/INT-01/pieces"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON).body(erreurJson));

        assertThatThrownBy(() -> client.ajouterPiece("INT-01", entree))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("Stock insuffisant pour la pièce FILT-01");
        serveur.verify();
    }
}
