package fr.lns.agripartage.web.commun;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(AccueilVueController.class)
@AutoConfigureMockMvc(addFilters = false)
class AccueilVueControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("GET / affiche l'accueil dans la mise en page commune")
    void accueil_miseEnPageCommune() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("accueil"))
                .andExpect(content().string(containsString("<title>Accueil – AgriPartage</title>")))
                .andExpect(content().string(containsString("/css/agripartage.css")))
                .andExpect(content().string(containsString("href=\"/materiels\"")))
                .andExpect(content().string(containsString("href=\"/factures\"")))
                .andExpect(content().string(containsString("gestion du matériel partagé de la CUMA")))
                .andExpect(content().string(not(containsString("message-erreur"))));
    }

    @Test
    @DisplayName("Un message de succès en attribut flash est affiché par le fragment messages")
    void accueil_messageSucces_affiche() throws Exception {
        mvc.perform(get("/").flashAttr(MessagesVue.SUCCES, "Réservation enregistrée"))
                .andExpect(status().isOk())
                .andExpect(flash().attributeCount(0))
                .andExpect(content().string(containsString("role=\"status\"")))
                .andExpect(content().string(containsString("Réservation enregistrée")));
    }

    @Test
    @DisplayName("La feuille de style commune est servie")
    void feuilleDeStyle_servie() throws Exception {
        mvc.perform(get("/css/agripartage.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(".message-erreur")));
    }
}
