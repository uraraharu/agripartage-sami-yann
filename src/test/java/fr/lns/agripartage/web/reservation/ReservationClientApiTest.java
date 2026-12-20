package fr.lns.agripartage.web.reservation;

import fr.lns.agripartage.api.reservation.EtatReservation;
import fr.lns.agripartage.api.reservation.ReservationDTO;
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
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(ReservationClientApi.class)
@Import(ClientApiConfiguration.class)
class ReservationClientApiTest {

    private static final String JSON_R0387 = """
            {"numReservation":"R-0387","dateDemande":"2026-08-01T09:00:00",
             "debut":"2026-08-13T07:00:00","fin":"2026-08-14T20:00:00",
             "statut":"DEMANDEE","numInventaireMateriel":"MOI-01","idDemandeur":2,"dureeHeures":37.00}""";

    @Autowired
    private ReservationClientApi clientApi;

    @Autowired
    private MockRestServiceServer serveur;

    @Test
    @DisplayName("lister et listerParMateriel appellent /api/reservations avec ou sans filtre")
    void lister_et_listerParMateriel() {
        serveur.expect(requestTo("http://api.test/api/reservations"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + JSON_R0387 + "]", MediaType.APPLICATION_JSON));

        List<ReservationDTO> toutes = clientApi.lister();
        assertThat(toutes).hasSize(1);
        assertThat(toutes.getFirst().numReservation()).isEqualTo("R-0387");
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/reservations?numInventaire=MOI-01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + JSON_R0387 + "]", MediaType.APPLICATION_JSON));

        List<ReservationDTO> filtrees = clientApi.listerParMateriel("MOI-01");
        assertThat(filtrees).hasSize(1);
        serveur.verify();
    }

    @Test
    @DisplayName("trouver, creer et modifier appellent les endpoints REST et retournent le DTO")
    void trouver_creer_modifier() {
        serveur.expect(requestTo("http://api.test/api/reservations/R-0387"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(JSON_R0387, MediaType.APPLICATION_JSON));

        ReservationDTO trouvee = clientApi.trouver("R-0387");
        assertThat(trouvee.statut()).isEqualTo(EtatReservation.DEMANDEE);
        serveur.verify();
        serveur.reset();

        ReservationDTO entree = new ReservationDTO("R-0387", null,
                LocalDateTime.of(2026, 8, 13, 7, 0), LocalDateTime.of(2026, 8, 14, 20, 0),
                null, "MOI-01", 2, null);

        serveur.expect(requestTo("http://api.test/api/reservations"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(JSON_R0387));

        ReservationDTO creee = clientApi.creer(entree);
        assertThat(creee.dureeHeures()).isEqualByComparingTo(new BigDecimal("37.00"));
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/reservations/R-0387"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andRespond(withSuccess(JSON_R0387, MediaType.APPLICATION_JSON));

        ReservationDTO modifiee = clientApi.modifier("R-0387", entree);
        assertThat(modifiee.numReservation()).isEqualTo("R-0387");
        serveur.verify();
    }

    @Test
    @DisplayName("confirmer, annuler et supprimer appellent les endpoints dédiés")
    void confirmer_annuler_supprimer() {
        serveur.expect(requestTo("http://api.test/api/reservations/R-0387/confirmer?idConfirmateur=1"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(JSON_R0387.replace("DEMANDEE", "CONFIRMEE"), MediaType.APPLICATION_JSON));

        ReservationDTO confirmee = clientApi.confirmer("R-0387", 1);
        assertThat(confirmee.statut()).isEqualTo(EtatReservation.CONFIRMEE);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/reservations/R-0387/annuler"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(JSON_R0387.replace("DEMANDEE", "ANNULEE"), MediaType.APPLICATION_JSON));

        ReservationDTO annulee = clientApi.annuler("R-0387");
        assertThat(annulee.statut()).isEqualTo(EtatReservation.ANNULEE);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/reservations/R-0387"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());

        clientApi.supprimer("R-0387");
        serveur.verify();
    }

    @Test
    @DisplayName("les erreurs 400 et 409 de l'API sont traduites en ErreurApiException avec leur message")
    void erreursApi_traduites() {
        serveur.expect(requestTo("http://api.test/api/reservations/R-0387/confirmer?idConfirmateur=2"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statut\":409,\"message\":\"Seul le responsable du matériel MOI-01 peut confirmer cette réservation (RG24)\"}"));

        assertThatThrownBy(() -> clientApi.confirmer("R-0387", 2))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("Seul le responsable du matériel MOI-01 peut confirmer cette réservation (RG24)")
                .extracting("statut").isEqualTo(409);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/reservations"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statut\":400,\"message\":\"La date de fin doit être postérieure à la date de début\"}"));

        assertThatThrownBy(() -> clientApi.creer(new ReservationDTO(
                "R-0389", null, LocalDateTime.now(), LocalDateTime.now().minusHours(1),
                null, "MOI-01", 2, null)))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("La date de fin doit être postérieure à la date de début")
                .extracting("statut").isEqualTo(400);
        serveur.verify();
    }
}
