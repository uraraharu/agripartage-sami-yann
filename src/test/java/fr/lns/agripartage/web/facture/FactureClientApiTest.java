package fr.lns.agripartage.web.facture;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.lns.agripartage.api.facture.FactureDTO;
import fr.lns.agripartage.api.facture.StatutFacture;
import fr.lns.agripartage.web.commun.ClientApiConfiguration;
import fr.lns.agripartage.web.commun.ErreurApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static fr.lns.agripartage.web.facture.DonneesFacture.SIRET_EARL;
import static fr.lns.agripartage.web.facture.DonneesFacture.SIRET_GAEC;
import static fr.lns.agripartage.web.facture.DonneesFacture.facture;
import static fr.lns.agripartage.web.facture.DonneesFacture.facture2026_0214;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(FactureClientApi.class)
@Import(ClientApiConfiguration.class)
class FactureClientApiTest {

    private static final String API = "http://api.test/api/factures";

    @Autowired
    private FactureClientApi client;

    @Autowired
    private MockRestServiceServer serveur;

    @Autowired
    private ObjectMapper json;

    private void repondre(String url, HttpMethod methode, Object corps) throws Exception {
        serveur.expect(requestTo(url)).andExpect(method(methode))
                .andRespond(withSuccess(json.writeValueAsString(corps), MediaType.APPLICATION_JSON));
    }

    @Nested
    @DisplayName("Lecture")
    class Lecture {

        @Test
        @DisplayName("lister sans exploitation : GET /api/factures sans filtre")
        void lister_sansSiret_toutesLesFactures() throws Exception {
            repondre(API, HttpMethod.GET, List.of(facture2026_0214(StatutFacture.EMISE, null)));

            List<FactureDTO> factures = client.lister(null);

            assertThat(factures).extracting(FactureDTO::numFacture).containsExactly("2026-0214");
            assertThat(factures.get(0).moisFacture()).isEqualTo(YearMonth.of(2026, 8));
            serveur.verify();
        }

        @Test
        @DisplayName("lister avec une exploitation : paramètre siret transmis ; SIRET blanc ignoré")
        void lister_avecSiret_filtreTransmis() throws Exception {
            repondre(API + "?siret=" + SIRET_GAEC, HttpMethod.GET, List.of());
            repondre(API, HttpMethod.GET, List.of());

            assertThat(client.lister(SIRET_GAEC)).isEmpty();
            assertThat(client.lister("  ")).isEmpty();
            serveur.verify();
        }

        @Test
        @DisplayName("listerEnRetard ne garde que les factures au statut « en retard »")
        void listerEnRetard_filtreLeStatut() throws Exception {
            repondre(API, HttpMethod.GET, List.of(
                    facture("2026-0001", SIRET_GAEC, StatutFacture.PAYEE),
                    facture("2026-0002", SIRET_EARL, StatutFacture.EN_RETARD),
                    facture("2026-0003", SIRET_GAEC, StatutFacture.EMISE)));

            assertThat(client.listerEnRetard()).extracting(FactureDTO::numFacture).containsExactly("2026-0002");
        }

        @Test
        @DisplayName("trouver : GET /api/factures/{numéro} ; inconnue → ErreurApiException 404")
        void trouver_parNumero() throws Exception {
            repondre(API + "/2026-0214", HttpMethod.GET, facture2026_0214(StatutFacture.EMISE, null));
            serveur.expect(requestTo(API + "/2026-9999"))
                    .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                            .body("{\"statut\":404,\"message\":\"Aucune facture avec le numéro 2026-9999\"}"));

            assertThat(client.trouver("2026-0214").totalTTC()).isEqualByComparingTo("3725.40");
            assertThatThrownBy(() -> client.trouver("2026-9999"))
                    .isInstanceOf(ErreurApiException.class)
                    .hasMessage("Aucune facture avec le numéro 2026-9999");
        }
    }

    @Nested
    @DisplayName("Écritures")
    class Ecritures {

        @Test
        @DisplayName("generer : POST /api/factures/generation avec siret, mois et date d'émission")
        void generer_avecDateEmission() throws Exception {
            repondre(API + "/generation?siret=" + SIRET_GAEC + "&mois=2026-08&dateEmission=2026-09-05",
                    HttpMethod.POST, facture2026_0214(StatutFacture.EMISE, null));

            FactureDTO facture = client.generer(SIRET_GAEC, YearMonth.of(2026, 8), LocalDate.of(2026, 9, 5));

            assertThat(facture.numFacture()).isEqualTo("2026-0214");
            serveur.verify();
        }

        @Test
        @DisplayName("generer sans date d'émission : paramètre omis (l'API prend la date du jour)")
        void generer_sansDateEmission_parametreOmis() throws Exception {
            repondre(API + "/generation?siret=" + SIRET_GAEC + "&mois=2026-08",
                    HttpMethod.POST, facture2026_0214(StatutFacture.EMISE, null));

            client.generer(SIRET_GAEC, YearMonth.of(2026, 8), null);

            serveur.verify();
        }

        @Test
        @DisplayName("generer d'un mois déjà facturé : le 409 de l'API remonte avec son message (RG45)")
        void generer_moisDejaFacture_409() {
            serveur.expect(requestTo(API + "/generation?siret=" + SIRET_GAEC + "&mois=2026-08"))
                    .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                            .body("{\"statut\":409,\"message\":\"L'exploitation a déjà une facture pour 2026-08 (RG45)\"}"));

            assertThatThrownBy(() -> client.generer(SIRET_GAEC, YearMonth.of(2026, 8), null))
                    .isInstanceOf(ErreurApiException.class)
                    .hasMessage("L'exploitation a déjà une facture pour 2026-08 (RG45)")
                    .extracting("statut").isEqualTo(409);
        }

        @Test
        @DisplayName("enregistrerPaiement : PUT /api/factures/{numéro}/paiement?datePaiement=…")
        void enregistrerPaiement_put() throws Exception {
            repondre(API + "/2026-0214/paiement?datePaiement=2026-09-20", HttpMethod.PUT,
                    facture2026_0214(StatutFacture.PAYEE, LocalDate.of(2026, 9, 20)));

            FactureDTO facture = client.enregistrerPaiement("2026-0214", LocalDate.of(2026, 9, 20));

            assertThat(facture.statut()).isEqualTo(StatutFacture.PAYEE);
            serveur.verify();
        }
    }
}
