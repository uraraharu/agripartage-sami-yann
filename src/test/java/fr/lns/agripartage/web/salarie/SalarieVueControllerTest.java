package fr.lns.agripartage.web.salarie;

import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.SalarieDTO;
import fr.lns.agripartage.api.salarie.TauxHoraireDTO;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(SalarieVueController.class)
@AutoConfigureMockMvc(addFilters = false)
class SalarieVueControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SalarieClientApi clientApi;

    private static SalarieDTO s02() {
        return new SalarieDTO("S02", "Brousse", "Thomas",
                Poste.CHAUFFEUR_MECANICIEN, LocalDate.of(2022, 4, 1), true);
    }

    @Test
    @DisplayName("GET /salaries et GET /salaries/{matricule} affichent les salariés et leurs taux")
    void lister_et_detail() throws Exception {
        when(clientApi.lister()).thenReturn(List.of(s02()));
        mvc.perform(get("/salaries"))
                .andExpect(status().isOk())
                .andExpect(view().name("salaries/liste"))
                .andExpect(model().attribute("salaries", hasSize(1)))
                .andExpect(content().string(containsString("Brousse")))
                .andExpect(content().string(containsString("Habilité (RG37)")));

        when(clientApi.trouver("S02")).thenReturn(s02());
        when(clientApi.listerTauxHoraires("S02"))
                .thenReturn(List.of(new TauxHoraireDTO(2026, new BigDecimal("31.00"))));
        mvc.perform(get("/salaries/S02"))
                .andExpect(status().isOk())
                .andExpect(view().name("salaries/detail"))
                .andExpect(model().attribute("tauxHoraires", hasSize(1)))
                .andExpect(content().string(containsString("31.00")));
    }

    @Test
    @DisplayName("POST /salaries crée ou réaffiche le formulaire avec le message de l'API")
    void creer_succesEtErreur() throws Exception {
        when(clientApi.creer(any(SalarieDTO.class))).thenReturn(s02());
        mvc.perform(post("/salaries")
                        .param("matricule", "S02")
                        .param("nom", "Brousse")
                        .param("prenom", "Thomas")
                        .param("poste", "CHAUFFEUR_MECANICIEN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/salaries/S02"))
                .andExpect(flash().attribute(MessagesVue.SUCCES,
                        "Le salarié Thomas Brousse (S02) a été créé."));

        when(clientApi.creer(any(SalarieDTO.class)))
                .thenThrow(new ErreurApiException(400, "Le matricule doit respecter le format SNN"));
        mvc.perform(post("/salaries")
                        .param("matricule", "ABC")
                        .param("nom", "Brousse")
                        .param("prenom", "Thomas")
                        .param("poste", "CHAUFFEUR_MECANICIEN"))
                .andExpect(status().isOk())
                .andExpect(view().name("salaries/formulaire"))
                .andExpect(model().attribute(MessagesVue.ERREUR, "Le matricule doit respecter le format SNN"))
                .andExpect(content().string(containsString("ABC")));
    }

    @Test
    @DisplayName("ajout et correction de taux horaire annuel (RG36)")
    void tauxHoraires_ajoutEtModification() throws Exception {
        when(clientApi.ajouterTauxHoraire(eq("S02"), any(TauxHoraireDTO.class)))
                .thenReturn(new TauxHoraireDTO(2026, new BigDecimal("31.00")));
        mvc.perform(post("/salaries/S02/taux")
                        .param("annee", "2026")
                        .param("tauxHoraire", "31.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/salaries/S02"))
                .andExpect(flash().attribute(MessagesVue.SUCCES,
                        "Le taux horaire 2026 (31.00 € HT/h) a été enregistré."));

        when(clientApi.trouver("S02")).thenReturn(s02());
        when(clientApi.listerTauxHoraires("S02")).thenReturn(List.of());
        when(clientApi.ajouterTauxHoraire(eq("S02"), any(TauxHoraireDTO.class)))
                .thenThrow(new ErreurApiException(409, "Le salarié « S02 » a déjà un taux horaire pour l'année 2026"));
        mvc.perform(post("/salaries/S02/taux")
                        .param("annee", "2026")
                        .param("tauxHoraire", "31.00"))
                .andExpect(status().isOk())
                .andExpect(view().name("salaries/detail"))
                .andExpect(model().attribute(MessagesVue.ERREUR,
                        "Le salarié « S02 » a déjà un taux horaire pour l'année 2026"));

        when(clientApi.trouverTauxHoraire("S02", 2026))
                .thenReturn(new TauxHoraireDTO(2026, new BigDecimal("31.00")));
        mvc.perform(get("/salaries/S02/taux/2026/modifier"))
                .andExpect(status().isOk())
                .andExpect(view().name("salaries/formulaire-taux"));

        when(clientApi.modifierTauxHoraire(eq("S02"), eq(2026), any(TauxHoraireDTO.class)))
                .thenReturn(new TauxHoraireDTO(2026, new BigDecimal("32.50")));
        mvc.perform(post("/salaries/S02/taux/2026").param("tauxHoraire", "32.50"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/salaries/S02"))
                .andExpect(flash().attribute(MessagesVue.SUCCES,
                        "Le taux horaire 2026 a été corrigé à 32.50 € HT/h."));
    }

    @Test
    @DisplayName("GET/POST modification et suppression d'un salarié")
    void modifier_et_supprimer() throws Exception {
        when(clientApi.trouver("S02")).thenReturn(s02());
        mvc.perform(get("/salaries/S02/modifier"))
                .andExpect(status().isOk())
                .andExpect(view().name("salaries/formulaire"));

        when(clientApi.modifier(eq("S02"), any(SalarieDTO.class))).thenReturn(s02());
        mvc.perform(post("/salaries/S02")
                        .param("nom", "Brousse")
                        .param("prenom", "Thomas")
                        .param("poste", "CHAUFFEUR_MECANICIEN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/salaries/S02"));

        mvc.perform(post("/salaries/S02/supprimer"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/salaries"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "Le salarié S02 a été supprimé."));
    }
}
