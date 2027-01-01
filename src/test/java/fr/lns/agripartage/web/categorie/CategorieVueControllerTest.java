package fr.lns.agripartage.web.categorie;

import fr.lns.agripartage.api.categorie.CategorieDTO;
import fr.lns.agripartage.api.categorie.TarifDTO;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(CategorieVueController.class)
@AutoConfigureMockMvc(addFilters = false)
class CategorieVueControllerTest {

    private static final CategorieDTO TRACTEUR = new CategorieDTO(1, "Tracteur", UniteFacturation.HEURE);
    private static final TarifDTO TARIF_2025 = new TarifDTO(2025, new BigDecimal("40.00"));
    private static final TarifDTO TARIF_2026 = new TarifDTO(2026, new BigDecimal("1042.50"));

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CategorieClientApi clientApi;

    @Test
    @DisplayName("GET /categories affiche la liste des catégories avec leur unité")
    void lister_afficheCategories() throws Exception {
        when(clientApi.lister()).thenReturn(List.of(TRACTEUR, new CategorieDTO(2, "Semoir", UniteFacturation.HECTARE)));

        mvc.perform(get("/categories"))
                .andExpect(status().isOk())
                .andExpect(view().name("categories/liste"))
                .andExpect(model().attribute("categories", hasSize(2)))
                .andExpect(content().string(containsString("Tracteur")))
                .andExpect(content().string(containsString("hectare")));
    }

    @Test
    @DisplayName("GET /categories/nouvelle propose les unités de facturation (RG17)")
    void formulaireCreation_afficheUnites() throws Exception {
        mvc.perform(get("/categories/nouvelle"))
                .andExpect(status().isOk())
                .andExpect(view().name("categories/formulaire"))
                .andExpect(model().attribute("creation", true))
                .andExpect(content().string(containsString("value=\"HECTARE\"")))
                .andExpect(content().string(containsString("Unité de facturation (définitive)")));
    }

    @Test
    @DisplayName("POST /categories crée la catégorie et redirige vers sa fiche")
    void creer_valide_redirige() throws Exception {
        when(clientApi.creer(any(CategorieDTO.class))).thenReturn(TRACTEUR);

        mvc.perform(post("/categories").param("libelle", "Tracteur").param("uniteFacturation", "HEURE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/categories/1"))
                .andExpect(flash().attribute(MessagesVue.SUCCES,
                        "La catégorie « Tracteur » a été créée. Saisissez maintenant son tarif annuel."));

        ArgumentCaptor<CategorieDTO> envoye = ArgumentCaptor.forClass(CategorieDTO.class);
        verify(clientApi).creer(envoye.capture());
        assertThat(envoye.getValue().uniteFacturation()).isEqualTo(UniteFacturation.HEURE);
    }

    @Test
    @DisplayName("POST /categories refusé (409) réaffiche le formulaire avec le message et la saisie")
    void creer_refuse_reafficheFormulaire() throws Exception {
        when(clientApi.creer(any(CategorieDTO.class)))
                .thenThrow(new ErreurApiException(409, "Une catégorie nommée « Tracteur » existe déjà"));

        mvc.perform(post("/categories").param("libelle", "Tracteur").param("uniteFacturation", "HEURE"))
                .andExpect(status().isOk())
                .andExpect(view().name("categories/formulaire"))
                .andExpect(model().attribute(MessagesVue.ERREUR, "Une catégorie nommée « Tracteur » existe déjà"))
                .andExpect(content().string(containsString("value=\"Tracteur\"")));
    }

    @Test
    @DisplayName("GET /categories/{id} affiche l'historique des tarifs et propose l'année suivant le dernier tarif")
    void detail_afficheTarifs() throws Exception {
        when(clientApi.trouver(1)).thenReturn(TRACTEUR);
        when(clientApi.listerTarifs(1)).thenReturn(List.of(TARIF_2025, TARIF_2026));

        mvc.perform(get("/categories/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("categories/detail"))
                .andExpect(model().attribute("tarifs", hasSize(2)))
                .andExpect(content().string(containsString("1 042,50 € / heure")))
                .andExpect(content().string(containsString("40,00 € / heure")))
                .andExpect(content().string(containsString("value=\"2027\"")));
    }

    @Test
    @DisplayName("GET /categories/{id} sans tarif signale que les bons ne peuvent pas être chiffrés")
    void detail_sansTarif_signale() throws Exception {
        when(clientApi.trouver(1)).thenReturn(TRACTEUR);
        when(clientApi.listerTarifs(1)).thenReturn(List.of());

        mvc.perform(get("/categories/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucun tarif voté")));
    }

    @Test
    @DisplayName("GET /categories/{id} inconnu affiche la page d'erreur 404 avec le message de l'API")
    void detail_inconnu_404() throws Exception {
        when(clientApi.listerTarifs(9)).thenThrow(new ErreurApiException(404, "Aucune catégorie avec l'identifiant 9"));

        mvc.perform(get("/categories/9"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("erreur"))
                .andExpect(model().attribute(MessagesVue.ERREUR, "Aucune catégorie avec l'identifiant 9"));
    }

    @Test
    @DisplayName("GET /categories/{id}/modifier n'affiche pas l'unité dans un champ modifiable (RG17)")
    void formulaireModification_uniteNonModifiable() throws Exception {
        when(clientApi.trouver(1)).thenReturn(TRACTEUR);

        mvc.perform(get("/categories/1/modifier"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("creation", false))
                .andExpect(content().string(not(containsString("<select"))))
                .andExpect(content().string(containsString("Fixée à la création")));
    }

    @Test
    @DisplayName("POST /categories/{id} modifie le libellé, ou réaffiche le formulaire si l'API refuse")
    void modifier_succesEtRefus() throws Exception {
        when(clientApi.modifier(eq(1), any(CategorieDTO.class))).thenReturn(TRACTEUR);
        mvc.perform(post("/categories/1").param("libelle", "Tracteur"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/categories/1"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "La catégorie « Tracteur » a été modifiée."));

        when(clientApi.modifier(eq(1), any(CategorieDTO.class)))
                .thenThrow(new ErreurApiException(400, "Le libellé de la catégorie est obligatoire"));
        mvc.perform(post("/categories/1").param("libelle", " "))
                .andExpect(status().isOk())
                .andExpect(view().name("categories/formulaire"))
                .andExpect(model().attribute(MessagesVue.ERREUR, "Le libellé de la catégorie est obligatoire"));
    }

    @Test
    @DisplayName("POST /categories/{id}/supprimer redirige vers la liste, ou vers la fiche si la catégorie est utilisée")
    void supprimer_succesEtRefus() throws Exception {
        mvc.perform(post("/categories/1/supprimer"))
                .andExpect(redirectedUrl("/categories"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "La catégorie a été supprimée."));

        doThrow(new ErreurApiException(409, "Opération refusée : elle viole une contrainte d'intégrité des données"))
                .when(clientApi).supprimer(2);
        mvc.perform(post("/categories/2/supprimer"))
                .andExpect(redirectedUrl("/categories/2"))
                .andExpect(flash().attribute(MessagesVue.ERREUR,
                        "Opération refusée : elle viole une contrainte d'intégrité des données"));
    }

    @Test
    @DisplayName("POST /categories/{id}/tarifs enregistre le tarif et redirige vers la fiche")
    void ajouterTarif_valide_redirige() throws Exception {
        when(clientApi.ajouterTarif(eq(1), any(TarifDTO.class))).thenReturn(TARIF_2026);

        mvc.perform(post("/categories/1/tarifs").param("annee", "2026").param("prixUnitaire", "1042.50"))
                .andExpect(redirectedUrl("/categories/1"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "Le tarif 2026 a été enregistré."));

        ArgumentCaptor<TarifDTO> envoye = ArgumentCaptor.forClass(TarifDTO.class);
        verify(clientApi).ajouterTarif(eq(1), envoye.capture());
        assertThat(envoye.getValue().prixUnitaire()).isEqualByComparingTo("1042.50");
    }

    @Test
    @DisplayName("POST /categories/{id}/tarifs pour une année déjà tarifée (RG18) réaffiche la fiche avec le message")
    void ajouterTarif_anneeExistante_reafficheFiche() throws Exception {
        when(clientApi.trouver(1)).thenReturn(TRACTEUR);
        when(clientApi.listerTarifs(1)).thenReturn(List.of(TARIF_2026));
        when(clientApi.ajouterTarif(eq(1), any(TarifDTO.class))).thenThrow(new ErreurApiException(409,
                "La catégorie « Tracteur » a déjà un tarif pour l'année 2026 (RG18)"));

        mvc.perform(post("/categories/1/tarifs").param("annee", "2026").param("prixUnitaire", "45.00"))
                .andExpect(status().isOk())
                .andExpect(view().name("categories/detail"))
                .andExpect(model().attribute(MessagesVue.ERREUR,
                        "La catégorie « Tracteur » a déjà un tarif pour l'année 2026 (RG18)"))
                .andExpect(content().string(containsString("value=\"45.00\"")));
    }

    @Test
    @DisplayName("POST /categories/{id}/tarifs/{annee} corrige le prix, ou affiche le refus de l'API")
    void modifierTarif_succesEtRefus() throws Exception {
        when(clientApi.modifierTarif(eq(1), eq(2026), any(TarifDTO.class))).thenReturn(TARIF_2026);
        mvc.perform(post("/categories/1/tarifs/2026").param("prixUnitaire", "43.00"))
                .andExpect(redirectedUrl("/categories/1"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "Le tarif 2026 a été corrigé."));

        when(clientApi.modifierTarif(eq(1), eq(2025), any(TarifDTO.class))).thenThrow(new ErreurApiException(400,
                "Le prix unitaire du tarif doit être strictement positif"));
        mvc.perform(post("/categories/1/tarifs/2025").param("prixUnitaire", "0"))
                .andExpect(redirectedUrl("/categories/1"))
                .andExpect(flash().attribute(MessagesVue.ERREUR,
                        "Le prix unitaire du tarif doit être strictement positif"));
    }

    @Test
    @DisplayName("anneeSuivante : dernière année + 1, ou aucune sans tarif")
    void anneeSuivante() {
        assertThat(CategorieVueController.anneeSuivante(List.of(TARIF_2026, TARIF_2025))).isEqualTo(2027);
        assertThat(CategorieVueController.anneeSuivante(List.of())).isNull();
    }
}
