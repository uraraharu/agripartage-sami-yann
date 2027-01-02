package fr.lns.agripartage.web.commun;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.ResourceAccessException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Page d'erreur des écrans : un contrôleur de test lève les erreurs de l'API ; le rendu passe par
 * Thymeleaf comme dans l'application (gabarits erreur.html et fragments).
 */
@WebMvcTest(GestionnaireErreursVueTest.ControleurEnErreur.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GestionnaireErreursVueTest.ControleurEnErreur.class)
class GestionnaireErreursVueTest {

    /** Contrôleur de test ; classe interne d'un test, donc ignorée par le scan de l'application. */
    @Controller
    static class ControleurEnErreur {

        @GetMapping("/test/interdit")
        String interdit() {
            throw new ErreurApiException(403, "Vous n'avez pas le droit d'effectuer cette opération");
        }

        @GetMapping("/test/introuvable")
        String introuvable() {
            throw new ErreurApiException(404, "Aucun matériel avec le numéro TRA-99");
        }

        @GetMapping("/test/conflit")
        String conflit() {
            throw new ErreurApiException(409, "Le bon <b>0412</b> est déjà facturé");
        }

        @GetMapping("/test/serveur")
        String serveur() {
            throw new ErreurApiException(500, TraducteurErreursApi.MESSAGE_ERREUR_SERVEUR);
        }

        @GetMapping("/test/injoignable")
        String injoignable() {
            throw new ResourceAccessException("Connection refused: localhost/127.0.0.1:8080");
        }

        /** Paramètre typé, comme {@code ?statut=EN_RETARD} sur la liste des factures. */
        @GetMapping("/test/filtre")
        String filtre(@RequestParam(required = false) Thread.State etat) {
            return "accueil";
        }

        @GetMapping("/test/obligatoire")
        String obligatoire(@RequestParam String siret) {
            return "accueil";
        }
    }

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("403 de l'API : page d'erreur en 403 avec le titre Accès refusé")
    void erreurApi_403_accesRefuse() throws Exception {
        mvc.perform(get("/test/interdit"))
                .andExpect(status().isForbidden())
                .andExpect(view().name("erreur"))
                .andExpect(model().attribute("statut", 403))
                .andExpect(content().string(containsString("Accès refusé")));
    }

    @Test
    @DisplayName("404 de l'API : page d'erreur en 404 avec le message de l'API")
    void erreurApi_404_pageErreurAvecMessage() throws Exception {
        mvc.perform(get("/test/introuvable"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("erreur"))
                .andExpect(model().attribute("statut", 404))
                .andExpect(model().attribute(MessagesVue.ERREUR, "Aucun matériel avec le numéro TRA-99"))
                .andExpect(content().string(containsString("Introuvable")))
                .andExpect(content().string(containsString("Aucun matériel avec le numéro TRA-99")))
                .andExpect(content().string(containsString("Navigation principale")));
    }

    @Test
    @DisplayName("409 de l'API : page en 409, message échappé (pas d'injection HTML)")
    void erreurApi_409_messageEchappe() throws Exception {
        mvc.perform(get("/test/conflit"))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("Opération impossible")))
                .andExpect(content().string(containsString("Le bon &lt;b&gt;0412&lt;/b&gt; est déjà facturé")))
                .andExpect(content().string(not(containsString("<b>0412</b>"))));
    }

    @Test
    @DisplayName("5xx de l'API : 502 avec le message générique")
    void erreurApi_500_502() throws Exception {
        mvc.perform(get("/test/serveur"))
                .andExpect(status().isBadGateway())
                .andExpect(model().attribute(MessagesVue.ERREUR, TraducteurErreursApi.MESSAGE_ERREUR_SERVEUR))
                .andExpect(content().string(containsString("Service indisponible")));
    }

    @Test
    @DisplayName("API injoignable : 503, sans l'adresse ni le détail de la connexion")
    void apiInjoignable_503() throws Exception {
        mvc.perform(get("/test/injoignable"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(model().attribute(MessagesVue.ERREUR, GestionnaireErreursVue.MESSAGE_API_INJOIGNABLE))
                .andExpect(content().string(not(containsString("Connection refused"))));
    }

    @Test
    @DisplayName("Paramètre d'adresse illisible : page d'erreur 400 qui nomme le paramètre, sans reprendre la valeur")
    void parametreInvalide_400() throws Exception {
        mvc.perform(get("/test/filtre").param("etat", "<script>XYZ</script>"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("erreur"))
                .andExpect(model().attribute(MessagesVue.ERREUR,
                        "Adresse invalide : la valeur du paramètre « etat » n'est pas reconnue."))
                .andExpect(content().string(containsString("Navigation principale")))
                .andExpect(content().string(not(containsString("XYZ"))))
                .andExpect(content().string(not(containsString("Whitelabel"))));
    }

    @Test
    @DisplayName("Paramètre valide : la page s'affiche normalement")
    void parametreValide_200() throws Exception {
        mvc.perform(get("/test/filtre").param("etat", "RUNNABLE"))
                .andExpect(status().isOk())
                .andExpect(view().name("accueil"));
    }

    @Test
    @DisplayName("Paramètre obligatoire absent : page d'erreur 400 qui nomme le paramètre")
    void parametreManquant_400() throws Exception {
        mvc.perform(get("/test/obligatoire"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("erreur"))
                .andExpect(model().attribute(MessagesVue.ERREUR,
                        "Adresse incomplète : le paramètre « siret » est obligatoire."));
    }
}
