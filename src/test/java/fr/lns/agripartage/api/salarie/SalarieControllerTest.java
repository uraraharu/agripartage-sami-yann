package fr.lns.agripartage.api.salarie;

import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SalarieController.class)
@AutoConfigureMockMvc(addFilters = false)
class SalarieControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SalarieService service;

    private static Salarie salarie() {
        return new Salarie("S01", "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN);
    }

    @Test
    @DisplayName("GET liste renvoie les salariés avec leur aptitude à conduire (RG37)")
    void lister_renvoie200() throws Exception {
        when(service.lister()).thenReturn(List.of(salarie()));

        mvc.perform(get("/api/salaries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].matricule").value("S01"))
                .andExpect(jsonPath("$[0].peutConduire").value(true));
    }

    @Test
    @DisplayName("GET d'un matricule inconnu renvoie 404")
    void trouver_inconnu_renvoie404() throws Exception {
        when(service.trouver("S99")).thenThrow(new RessourceIntrouvableException("Aucun salarié avec le matricule S99"));

        mvc.perform(get("/api/salaries/S99")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST valide renvoie 201 et l'emplacement")
    void creer_valide_renvoie201() throws Exception {
        when(service.creer(any(SalarieDTO.class))).thenReturn(salarie());

        mvc.perform(post("/api/salaries").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matricule\":\"S01\",\"nom\":\"Martin\",\"prenom\":\"Paul\",\"poste\":\"CHAUFFEUR_MECANICIEN\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/salaries/S01"));
    }

    @Test
    @DisplayName("POST avec un corps absent renvoie 400")
    void creer_sansCorps_renvoie400() throws Exception {
        mvc.perform(post("/api/salaries").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT invalide renvoie 400 avec le message de l'entité")
    void modifier_invalide_renvoie400() throws Exception {
        when(service.modifier(eq("S01"), any(SalarieDTO.class)))
                .thenThrow(new IllegalArgumentException("Le nom du salarié est obligatoire"));

        mvc.perform(put("/api/salaries/S01").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"\",\"prenom\":\"Paul\",\"poste\":\"CHAUFFEUR_MECANICIEN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Le nom du salarié est obligatoire"));
    }

    @Test
    @DisplayName("DELETE renvoie 204")
    void supprimer_renvoie204() throws Exception {
        mvc.perform(delete("/api/salaries/S01")).andExpect(status().isNoContent());

        verify(service).supprimer("S01");
    }

    @Test
    @DisplayName("GET /api/salaries/{matricule}/taux renvoie les taux horaires du salarié")
    void listerTauxHoraires_renvoie200() throws Exception {
        Salarie salarie = salarie();
        TauxHoraire taux = salarie.ajouterTauxHoraire(2026, new BigDecimal("31.00"));
        when(service.listerTauxHoraires("S01")).thenReturn(List.of(taux));

        mvc.perform(get("/api/salaries/S01/taux"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].annee").value(2026))
                .andExpect(jsonPath("$[0].tauxHoraire").value(31.00));
    }

    @Test
    @DisplayName("POST /api/salaries/{matricule}/taux renvoie 201 et l'emplacement")
    void ajouterTauxHoraire_renvoie201() throws Exception {
        Salarie salarie = salarie();
        TauxHoraire taux = salarie.ajouterTauxHoraire(2026, new BigDecimal("31.00"));
        when(service.ajouterTauxHoraire(eq("S01"), any(TauxHoraireDTO.class))).thenReturn(taux);

        mvc.perform(post("/api/salaries/S01/taux").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"annee\":2026,\"tauxHoraire\":31.00}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/salaries/S01/taux/2026"))
                .andExpect(jsonPath("$.tauxHoraire").value(31.00));
    }

    @Test
    @DisplayName("PUT /api/salaries/{matricule}/taux/{annee} met à jour le taux horaire")
    void modifierTauxHoraire_renvoie200() throws Exception {
        Salarie salarie = salarie();
        TauxHoraire taux = salarie.ajouterTauxHoraire(2026, new BigDecimal("32.50"));
        when(service.modifierTauxHoraire(eq("S01"), eq(2026), any(TauxHoraireDTO.class))).thenReturn(taux);

        mvc.perform(put("/api/salaries/S01/taux/2026").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tauxHoraire\":32.50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tauxHoraire").value(32.50));
    }
}
