package fr.lns.agripartage.categorie;

import fr.lns.agripartage.commun.RessourceIntrouvableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategorieController.class)
class CategorieControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CategorieService service;

    @Test
    @DisplayName("GET liste renvoie les catégories")
    void lister_renvoie200() throws Exception {
        when(service.lister()).thenReturn(List.of(new Categorie("Tracteur", UniteFacturation.HEURE)));

        mvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].libelle").value("Tracteur"))
                .andExpect(jsonPath("$[0].uniteFacturation").value("HEURE"));
    }

    @Test
    @DisplayName("GET d'un identifiant inconnu renvoie 404")
    void trouver_inconnu_renvoie404() throws Exception {
        when(service.trouver(9)).thenThrow(new RessourceIntrouvableException("Aucune catégorie avec l'identifiant 9"));

        mvc.perform(get("/api/categories/9")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST valide renvoie 201")
    void creer_valide_renvoie201() throws Exception {
        when(service.creer(any(CategorieCreation.class))).thenReturn(new Categorie("Semoir", UniteFacturation.HECTARE));

        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"libelle\":\"Semoir\",\"uniteFacturation\":\"HECTARE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.libelle").value("Semoir"));
    }

    @Test
    @DisplayName("PUT d'un libellé déjà utilisé renvoie 409")
    void modifier_doublon_renvoie409() throws Exception {
        when(service.modifier(eq(1), any(CategorieModification.class)))
                .thenThrow(new IllegalStateException("Une catégorie nommée « Semoir » existe déjà"));

        mvc.perform(put("/api/categories/1").contentType(MediaType.APPLICATION_JSON).content("{\"libelle\":\"Semoir\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Une catégorie nommée « Semoir » existe déjà"));
    }

    @Test
    @DisplayName("DELETE d'une catégorie encore référencée renvoie 409 sans détail SQL")
    void supprimer_referencee_renvoie409() throws Exception {
        doThrow(new DataIntegrityViolationException("FK_MATERIEL_CATEGORIE violated")).when(service).supprimer(1);

        mvc.perform(delete("/api/categories/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Opération refusée : elle viole une contrainte d'intégrité des données"));
    }
}
