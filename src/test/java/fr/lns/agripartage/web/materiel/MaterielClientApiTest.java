package fr.lns.agripartage.web.materiel;

import fr.lns.agripartage.api.materiel.EtatMateriel;
import fr.lns.agripartage.api.materiel.MaterielDTO;
import fr.lns.agripartage.api.materiel.TypeMateriel;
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
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(MaterielClientApi.class)
@Import(ClientApiConfiguration.class)
class MaterielClientApiTest {

    private static final String JSON_MOI01 = """
            {"numInventaire":"MOI-01","type":"AUTOMOTEUR","designation":"Moissonneuse","etat":"DISPONIBLE",
             "idCategorie":1,"idResponsable":2,"puissanceCh":300,"compteurHoraire":2323.0}""";

    @Autowired
    private MaterielClientApi clientApi;

    @Autowired
    private MockRestServiceServer serveur;

    @Test
    @DisplayName("lister appelle /api/materiels, avec le filtre d'état seulement s'il est renseigné")
    void lister_avecEtSansEtat() {
        serveur.expect(requestTo("http://api.test/api/materiels"))
                .andRespond(withSuccess("[" + JSON_MOI01 + "]", MediaType.APPLICATION_JSON));
        serveur.expect(requestTo("http://api.test/api/materiels?etat=EN_PANNE"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertThat(clientApi.lister(null)).extracting(MaterielDTO::type).containsExactly(TypeMateriel.AUTOMOTEUR);
        assertThat(clientApi.lister(EtatMateriel.EN_PANNE)).isEmpty();
        serveur.verify();
    }

    @Test
    @DisplayName("trouver, creer, modifier et supprimer appellent les endpoints REST du matériel")
    void crud() {
        serveur.expect(requestTo("http://api.test/api/materiels/MOI-01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(JSON_MOI01, MediaType.APPLICATION_JSON));
        serveur.expect(requestTo("http://api.test/api/materiels"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.type").value("AUTOMOTEUR"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(JSON_MOI01));
        serveur.expect(requestTo("http://api.test/api/materiels/MOI-01"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.puissanceCh").value(300))
                .andRespond(withSuccess(JSON_MOI01, MediaType.APPLICATION_JSON));
        serveur.expect(requestTo("http://api.test/api/materiels/MOI-01"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());

        MaterielDTO dto = clientApi.trouver("MOI-01");
        clientApi.creer(dto);
        clientApi.modifier("MOI-01", dto);
        clientApi.supprimer("MOI-01");

        assertThat(dto.compteurHoraire()).isEqualByComparingTo("2323.0");
        serveur.verify();
    }

    @Test
    @DisplayName("changerEtat et coutEntretien passent l'état et l'année en paramètre")
    void etat_et_cout() {
        serveur.expect(requestTo("http://api.test/api/materiels/MOI-01/etat?etat=EN_PANNE"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(JSON_MOI01.replace("DISPONIBLE", "EN_PANNE"), MediaType.APPLICATION_JSON));
        serveur.expect(requestTo("http://api.test/api/materiels/MOI-01/cout-entretien?annee=2026"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"numInventaire\":\"MOI-01\",\"annee\":2026,\"montant\":420.50}",
                        MediaType.APPLICATION_JSON));

        assertThat(clientApi.changerEtat("MOI-01", EtatMateriel.EN_PANNE).etat()).isEqualTo(EtatMateriel.EN_PANNE);
        assertThat(clientApi.coutEntretien("MOI-01", 2026).montant()).isEqualByComparingTo(new BigDecimal("420.50"));
        serveur.verify();
    }

    @Test
    @DisplayName("un refus 409 de l'API (réforme définitive, RG13) devient une ErreurApiException avec son message")
    void changerEtat_refus_traduit() {
        serveur.expect(requestTo("http://api.test/api/materiels/MOI-01/etat?etat=DISPONIBLE"))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statut\":409,\"message\":\"Le matériel MOI-01 est réformé : son état ne peut plus changer (RG13)\"}"));

        assertThatThrownBy(() -> clientApi.changerEtat("MOI-01", EtatMateriel.DISPONIBLE))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("Le matériel MOI-01 est réformé : son état ne peut plus changer (RG13)")
                .extracting("statut").isEqualTo(409);
        serveur.verify();
    }
}
