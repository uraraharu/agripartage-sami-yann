package fr.lns.agripartage.web.categorie;

import fr.lns.agripartage.api.categorie.CategorieDTO;
import fr.lns.agripartage.api.categorie.TarifDTO;
import fr.lns.agripartage.api.categorie.UniteFacturation;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(CategorieClientApi.class)
@Import(ClientApiConfiguration.class)
class CategorieClientApiTest {

    private static final String JSON_TRACTEUR = "{\"id\":1,\"libelle\":\"Tracteur\",\"uniteFacturation\":\"HEURE\"}";
    private static final String JSON_TARIF_2026 = "{\"annee\":2026,\"prixUnitaire\":42.00}";

    @Autowired
    private CategorieClientApi clientApi;

    @Autowired
    private MockRestServiceServer serveur;

    @Test
    @DisplayName("lister et trouver appellent GET /api/categories")
    void lister_et_trouver() {
        serveur.expect(requestTo("http://api.test/api/categories"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + JSON_TRACTEUR + "]", MediaType.APPLICATION_JSON));
        serveur.expect(requestTo("http://api.test/api/categories/1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(JSON_TRACTEUR, MediaType.APPLICATION_JSON));

        List<CategorieDTO> categories = clientApi.lister();
        CategorieDTO tracteur = clientApi.trouver(1);

        assertThat(categories).extracting(CategorieDTO::libelle).containsExactly("Tracteur");
        assertThat(tracteur.uniteFacturation()).isEqualTo(UniteFacturation.HEURE);
        serveur.verify();
    }

    @Test
    @DisplayName("creer, modifier et supprimer envoient POST, PUT et DELETE avec le DTO en JSON")
    void creer_modifier_supprimer() {
        serveur.expect(requestTo("http://api.test/api/categories"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.uniteFacturation").value("HEURE"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(JSON_TRACTEUR));
        serveur.expect(requestTo("http://api.test/api/categories/1"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.libelle").value("Tracteur"))
                .andRespond(withSuccess(JSON_TRACTEUR, MediaType.APPLICATION_JSON));
        serveur.expect(requestTo("http://api.test/api/categories/1"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());

        CategorieDTO creee = clientApi.creer(new CategorieDTO(null, "Tracteur", UniteFacturation.HEURE));
        clientApi.modifier(1, new CategorieDTO(1, "Tracteur", null));
        clientApi.supprimer(1);

        assertThat(creee.id()).isEqualTo(1);
        serveur.verify();
    }

    @Test
    @DisplayName("listerTarifs, ajouterTarif et modifierTarif appellent /api/categories/{id}/tarifs")
    void tarifs() {
        serveur.expect(requestTo("http://api.test/api/categories/1/tarifs"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + JSON_TARIF_2026 + "]", MediaType.APPLICATION_JSON));
        serveur.expect(requestTo("http://api.test/api/categories/1/tarifs"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.annee").value(2026))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(JSON_TARIF_2026));
        serveur.expect(requestTo("http://api.test/api/categories/1/tarifs/2026"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.prixUnitaire").value(43.0))
                .andRespond(withSuccess("{\"annee\":2026,\"prixUnitaire\":43.00}", MediaType.APPLICATION_JSON));

        List<TarifDTO> tarifs = clientApi.listerTarifs(1);
        TarifDTO ajoute = clientApi.ajouterTarif(1, new TarifDTO(2026, new BigDecimal("42.00")));
        TarifDTO corrige = clientApi.modifierTarif(1, 2026, new TarifDTO(2026, new BigDecimal("43.0")));

        assertThat(tarifs).extracting(TarifDTO::annee).containsExactly(2026);
        assertThat(ajoute.prixUnitaire()).isEqualByComparingTo("42.00");
        assertThat(corrige.prixUnitaire()).isEqualByComparingTo("43.00");
        serveur.verify();
    }

    @Test
    @DisplayName("un refus 409 de l'API (année déjà tarifée, RG18) devient une ErreurApiException avec son message")
    void ajouterTarif_conflit_traduit() {
        serveur.expect(requestTo("http://api.test/api/categories/1/tarifs"))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"statut\":409,\"message\":\"La catégorie « Tracteur » a déjà un tarif pour l'année 2026 (RG18)\"}"));

        assertThatThrownBy(() -> clientApi.ajouterTarif(1, new TarifDTO(2026, new BigDecimal("45.00"))))
                .isInstanceOf(ErreurApiException.class)
                .hasMessage("La catégorie « Tracteur » a déjà un tarif pour l'année 2026 (RG18)")
                .extracting("statut").isEqualTo(409);
        serveur.verify();
    }
}
