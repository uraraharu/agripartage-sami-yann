package fr.lns.agripartage.api.personne;

import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PersonneController.class)
@AutoConfigureMockMvc(addFilters = false)
class PersonneControllerTest {

    private static final String SIRET = "81234567800019";
    private static final String JSON_CREATION = """
            {"nom":"Peyrat","prenom":"Jean","telPortable":"0612345678",
             "email":"jean.peyrat@gaec.fr","estRepresentant":true,"siretExploitation":"81234567800019"}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PersonneService service;

    private static Personne jean() {
        Exploitation gaec = new Exploitation(SIRET, "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
        Personne personne = new Personne("Peyrat", "Jean", gaec);
        personne.setTelPortable("0612345678");
        personne.setEmail("jean.peyrat@gaec.fr");
        personne.setEstRepresentant(true);
        return personne;
    }

    @Test
    @DisplayName("GET liste renvoie les personnes en JSON")
    void lister_renvoie200() throws Exception {
        when(service.lister()).thenReturn(List.of(jean()));

        mvc.perform(get("/api/personnes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nom").value("Peyrat"))
                .andExpect(jsonPath("$[0].prenom").value("Jean"))
                .andExpect(jsonPath("$[0].estRepresentant").value(true))
                .andExpect(jsonPath("$[0].siretExploitation").value(SIRET));
    }

    @Test
    @DisplayName("GET avec paramètre siret filtre par exploitation")
    void lister_parSiret_renvoie200() throws Exception {
        when(service.listerParExploitation(SIRET)).thenReturn(List.of(jean()));

        mvc.perform(get("/api/personnes").param("siret", SIRET))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].siretExploitation").value(SIRET));
    }

    @Test
    @DisplayName("GET d'un identifiant inconnu renvoie 404")
    void trouver_inconnu_renvoie404() throws Exception {
        when(service.trouver(9)).thenThrow(new RessourceIntrouvableException("Aucune personne avec l'identifiant 9"));

        mvc.perform(get("/api/personnes/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Aucune personne avec l'identifiant 9"));
    }

    @Test
    @DisplayName("POST valide renvoie 201")
    void creer_valide_renvoie201() throws Exception {
        when(service.creer(any(PersonneDTO.class))).thenReturn(jean());

        mvc.perform(post("/api/personnes").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nom").value("Peyrat"))
                .andExpect(jsonPath("$.estRepresentant").value(true));
    }

    @Test
    @DisplayName("POST avec donnée invalide renvoie 400 avec le message de l'entité")
    void creer_invalide_renvoie400() throws Exception {
        when(service.creer(any(PersonneDTO.class)))
                .thenThrow(new IllegalArgumentException("L'adresse mail n'a pas un format valide"));

        mvc.perform(post("/api/personnes").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("L'adresse mail n'a pas un format valide"));
    }

    @Test
    @DisplayName("PUT en conflit de représentant renvoie 409 (RG5)")
    void modifier_conflitRepresentant_renvoie409() throws Exception {
        when(service.modifier(eq(1), any(PersonneDTO.class)))
                .thenThrow(new IllegalStateException("L'exploitation " + SIRET + " a déjà un représentant (RG5)"));

        mvc.perform(put("/api/personnes/1").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("L'exploitation " + SIRET + " a déjà un représentant (RG5)"));
    }

    @Test
    @DisplayName("PUT /api/personnes/{id}/representant désigne le représentant et renvoie 200")
    void designerRepresentant_renvoie200() throws Exception {
        when(service.designerRepresentant(1)).thenReturn(jean());

        mvc.perform(put("/api/personnes/1/representant"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estRepresentant").value(true));
    }

    @Test
    @DisplayName("DELETE d'une personne encore référencée renvoie 409 sans détail SQL")
    void supprimer_referencee_renvoie409() throws Exception {
        doThrow(new DataIntegrityViolationException("FK_MATERIEL_PERSONNE violated")).when(service).supprimer(1);

        mvc.perform(delete("/api/personnes/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Opération refusée : elle viole une contrainte d'intégrité des données"));
    }

    @Test
    @DisplayName("DELETE renvoie 204")
    void supprimer_renvoie204() throws Exception {
        mvc.perform(delete("/api/personnes/1")).andExpect(status().isNoContent());

        verify(service).supprimer(1);
    }
}
