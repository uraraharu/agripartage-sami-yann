package fr.lns.agripartage.api.categorie;

import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategorieController.class)
@AutoConfigureMockMvc(addFilters = false)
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
        when(service.creer(any(CategorieDTO.class))).thenReturn(new Categorie("Semoir", UniteFacturation.HECTARE));

        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"libelle\":\"Semoir\",\"uniteFacturation\":\"HECTARE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.libelle").value("Semoir"));
    }

    @Test
    @DisplayName("PUT d'un libellé déjà utilisé renvoie 409")
    void modifier_doublon_renvoie409() throws Exception {
        when(service.modifier(eq(1), any(CategorieDTO.class)))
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

    @Test
    @DisplayName("GET des tarifs renvoie année et prix de chaque tarif")
    void listerTarifs_renvoie200() throws Exception {
        Categorie categorie = new Categorie("Tracteur", UniteFacturation.HEURE);
        Tarif tarif = categorie.ajouterTarif(2026, new BigDecimal("42.00"));
        when(service.listerTarifs(1)).thenReturn(List.of(tarif));

        mvc.perform(get("/api/categories/1/tarifs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].annee").value(2026))
                .andExpect(jsonPath("$[0].prixUnitaire").value(42.00));
    }

    @Test
    @DisplayName("POST d'un tarif renvoie 201 et l'adresse du tarif ; une année déjà tarifée renvoie 409")
    void ajouterTarif_creeOuConflit() throws Exception {
        Categorie categorie = new Categorie("Tracteur", UniteFacturation.HEURE);
        Tarif tarif = categorie.ajouterTarif(2026, new BigDecimal("42.00"));
        when(service.ajouterTarif(eq(1), any(TarifDTO.class))).thenReturn(tarif);

        mvc.perform(post("/api/categories/1/tarifs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"annee\":2026,\"prixUnitaire\":42.00}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/categories/1/tarifs/2026"))
                .andExpect(jsonPath("$.annee").value(2026));

        when(service.ajouterTarif(eq(1), any(TarifDTO.class)))
                .thenThrow(new IllegalStateException("La catégorie « Tracteur » a déjà un tarif pour l'année 2026 (RG18)"));
        mvc.perform(post("/api/categories/1/tarifs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"annee\":2026,\"prixUnitaire\":45.00}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("La catégorie « Tracteur » a déjà un tarif pour l'année 2026 (RG18)"));
    }

    @Test
    @DisplayName("GET et PUT d'un tarif annuel renvoient le tarif ; une année inconnue renvoie 404")
    void trouverEtModifierTarif() throws Exception {
        Categorie categorie = new Categorie("Tracteur", UniteFacturation.HEURE);
        Tarif tarif = categorie.ajouterTarif(2026, new BigDecimal("43.00"));
        when(service.trouverTarif(1, 2026)).thenReturn(tarif);
        when(service.modifierTarif(eq(1), eq(2026), any(TarifDTO.class))).thenReturn(tarif);
        when(service.trouverTarif(1, 2024))
                .thenThrow(new RessourceIntrouvableException("Aucun tarif pour la catégorie 1 en 2024"));

        mvc.perform(get("/api/categories/1/tarifs/2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prixUnitaire").value(43.00));
        mvc.perform(put("/api/categories/1/tarifs/2026").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prixUnitaire\":43.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.annee").value(2026));
        mvc.perform(get("/api/categories/1/tarifs/2024")).andExpect(status().isNotFound());
    }
}
