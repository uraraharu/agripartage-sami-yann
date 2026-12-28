package fr.lns.agripartage.web.salarie;

import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.SalarieDTO;
import fr.lns.agripartage.api.salarie.TauxHoraireDTO;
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

@RestClientTest(SalarieClientApi.class)
@Import(ClientApiConfiguration.class)
class SalarieClientApiTest {

    private static final String JSON_S02 = """
            {"matricule":"S02","nom":"Brousse","prenom":"Thomas","poste":"CHAUFFEUR_MECANICIEN",
             "dateEmbauche":"2022-04-01","peutConduire":true}""";
    private static final String JSON_TAUX = "{\"annee\":2026,\"tauxHoraire\":31.00}";

    @Autowired
    private SalarieClientApi clientApi;

    @Autowired
    private MockRestServiceServer serveur;

    @Test
    @DisplayName("opérations CRUD sur /api/salaries")
    void operations_salaries() {
        serveur.expect(requestTo("http://api.test/api/salaries"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + JSON_S02 + "]", MediaType.APPLICATION_JSON));
        assertThat(clientApi.lister()).hasSize(1);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/salaries/S02"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(JSON_S02, MediaType.APPLICATION_JSON));
        assertThat(clientApi.trouver("S02").peutConduire()).isTrue();
        serveur.verify();
        serveur.reset();

        SalarieDTO dto = new SalarieDTO("S02", "Brousse", "Thomas",
                Poste.CHAUFFEUR_MECANICIEN, LocalDate.of(2022, 4, 1), false);
        serveur.expect(requestTo("http://api.test/api/salaries"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(JSON_S02));
        assertThat(clientApi.creer(dto).matricule()).isEqualTo("S02");
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/salaries/S02"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(JSON_S02, MediaType.APPLICATION_JSON));
        assertThat(clientApi.modifier("S02", dto).matricule()).isEqualTo("S02");
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/salaries/S02"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());
        clientApi.supprimer("S02");
        serveur.verify();
    }

    @Test
    @DisplayName("gestion des taux horaires sur /api/salaries/{matricule}/taux")
    void operations_tauxHoraires() {
        serveur.expect(requestTo("http://api.test/api/salaries/S02/taux"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + JSON_TAUX + "]", MediaType.APPLICATION_JSON));
        assertThat(clientApi.listerTauxHoraires("S02")).hasSize(1);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/salaries/S02/taux/2026"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(JSON_TAUX, MediaType.APPLICATION_JSON));
        assertThat(clientApi.trouverTauxHoraire("S02", 2026).tauxHoraire()).isEqualByComparingTo("31.00");
        serveur.verify();
        serveur.reset();

        TauxHoraireDTO taux = new TauxHoraireDTO(2026, new BigDecimal("31.00"));
        serveur.expect(requestTo("http://api.test/api/salaries/S02/taux"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(JSON_TAUX));
        assertThat(clientApi.ajouterTauxHoraire("S02", taux).annee()).isEqualTo(2026);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/salaries/S02/taux/2026"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(JSON_TAUX, MediaType.APPLICATION_JSON));
        assertThat(clientApi.modifierTauxHoraire("S02", 2026, taux).annee()).isEqualTo(2026);
        serveur.verify();
        serveur.reset();

        serveur.expect(requestTo("http://api.test/api/salaries/S02/taux"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statut\":409,\"message\":\"Le salarié « S02 » a déjà un taux horaire pour l'année 2026\"}"));
        assertThatThrownBy(() -> clientApi.ajouterTauxHoraire("S02", taux))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("Le salarié « S02 » a déjà un taux horaire pour l'année 2026");
        serveur.verify();
    }
}
