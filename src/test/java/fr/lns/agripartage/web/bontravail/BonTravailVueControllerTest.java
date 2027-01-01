package fr.lns.agripartage.web.bontravail;

import fr.lns.agripartage.api.bontravail.BonTravailDTO;
import fr.lns.agripartage.api.categorie.CategorieDTO;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.materiel.EtatMateriel;
import fr.lns.agripartage.api.materiel.MaterielDTO;
import fr.lns.agripartage.api.materiel.TypeMateriel;
import fr.lns.agripartage.web.categorie.CategorieClientApi;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import fr.lns.agripartage.web.materiel.MaterielClientApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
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

@WebMvcTest(BonTravailVueController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(BonTravailVueControllerTest.HorlogeFixe.class)
class BonTravailVueControllerTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 20);
    private static final CategorieDTO MOISSONNEUSES = new CategorieDTO(1, "Moissonneuse-batteuse", UniteFacturation.HECTARE);

    @TestConfiguration
    static class HorlogeFixe {
        @Bean
        Clock horlogeDeTest() {
            return Clock.fixed(AUJOURDHUI.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        }
    }

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BonTravailClientApi clientApi;

    @MockitoBean
    private MaterielClientApi materielClientApi;

    @MockitoBean
    private CategorieClientApi categorieClientApi;

    private static final MaterielDTO MOISSONNEUSE = new MaterielDTO("MOI-01", TypeMateriel.AUTOMOTEUR,
            "Moissonneuse 300 ch", null, null, null, null, EtatMateriel.DISPONIBLE, 1, 2, 300,
            new BigDecimal("2337.5"), null, null, null);
    private static final MaterielDTO CHARRUE = new MaterielDTO("CHA-01", TypeMateriel.OUTIL_ATTELE,
            "Charrue 5 corps", null, null, null, null, EtatMateriel.DISPONIBLE, 1, 2, null, null, null,
            new BigDecimal("2.10"), 120);
    private static final MaterielDTO SEMOIR_REFORME = new MaterielDTO("SEM-01", TypeMateriel.OUTIL_ATTELE,
            "Vieux semoir", null, null, null, null, EtatMateriel.REFORME, 1, 2, null, null, null,
            new BigDecimal("3.00"), 80);

    private static BonTravailDTO bon0412(BigDecimal montantHT, String numFacture) {
        return new BonTravailDTO("0412", LocalDate.of(2026, 8, 14), new BigDecimal("18.50"), "Saint-Jean", null,
                new BigDecimal("2323.0"), new BigDecimal("2337.5"), "MOI-01", 2, "R-0387", "S01",
                new BigDecimal("12.00"), new BigDecimal("14.5"), montantHT, numFacture);
    }

    @BeforeEach
    void referentiels() {
        when(materielClientApi.lister(null)).thenReturn(List.of(MOISSONNEUSE, CHARRUE, SEMOIR_REFORME));
        when(materielClientApi.trouver("MOI-01")).thenReturn(MOISSONNEUSE);
        when(categorieClientApi.trouver(1)).thenReturn(MOISSONNEUSES);
    }

    @Test
    @DisplayName("GET /bons-travail affiche les bons, leur montant HT, le total et les bons non chiffrés")
    void lister_afficheMontantsEtTotal() throws Exception {
        BonTravailDTO nonChiffre = new BonTravailDTO("0413", LocalDate.of(2027, 1, 5), BigDecimal.ONE, null, null,
                null, null, "CHA-01", 2, null, null, null, null, null, null);
        when(clientApi.lister(null)).thenReturn(List.of(bon0412(new BigDecimal("3104.50"), "2026-0214"), nonChiffre));

        mvc.perform(get("/bons-travail"))
                .andExpect(status().isOk())
                .andExpect(view().name("bons-travail/liste"))
                .andExpect(model().attribute("bons", hasSize(2)))
                .andExpect(model().attribute("nombreNonChiffres", 1L))
                .andExpect(content().string(containsString("3 104,50 €")))
                .andExpect(content().string(containsString("non calculable")))
                .andExpect(content().string(containsString("2026-0214")))
                .andExpect(content().string(containsString("S01 (12.00 h)")));
    }

    @Test
    @DisplayName("GET /bons-travail?numInventaire= filtre les bons d'un matériel")
    void lister_filtreParMateriel() throws Exception {
        when(clientApi.lister("MOI-01")).thenReturn(List.of(bon0412(new BigDecimal("3104.50"), null)));

        mvc.perform(get("/bons-travail").param("numInventaire", " MOI-01 "))
                .andExpect(model().attribute("numInventaire", "MOI-01"))
                .andExpect(content().string(containsString("à facturer")));
        verify(clientApi).lister("MOI-01");
    }

    @Test
    @DisplayName("GET /bons-travail/nouveau propose la date du jour et les matériels non réformés (RG13)")
    void formulaireCreation_sansMateriel() throws Exception {
        mvc.perform(get("/bons-travail/nouveau"))
                .andExpect(status().isOk())
                .andExpect(view().name("bons-travail/formulaire"))
                .andExpect(model().attribute("materiels", hasSize(2)))
                .andExpect(content().string(containsString("value=\"2026-12-20\"")))
                .andExpect(content().string(containsString("Automoteur uniquement")))
                .andExpect(content().string(not(containsString("SEM-01"))));
    }

    @Test
    @DisplayName("GET /bons-travail/nouveau?numInventaire= d'un automoteur reprend son compteur comme départ (RG30)")
    void formulaireCreation_automoteur_compteurPropose() throws Exception {
        mvc.perform(get("/bons-travail/nouveau").param("numInventaire", "MOI-01"))
                .andExpect(content().string(containsString("Compteur actuel du matériel : 2337.5 h")))
                .andExpect(content().string(containsString("value=\"2337.5\"")))
                .andExpect(content().string(not(containsString("Automoteur uniquement"))));
    }

    @Test
    @DisplayName("GET /bons-travail/nouveau?numInventaire= d'un outil attelé ne demande pas de compteur (RG30)")
    void formulaireCreation_outil_sansCompteur() throws Exception {
        mvc.perform(get("/bons-travail/nouveau").param("numInventaire", "CHA-01"))
                .andExpect(content().string(not(containsString("compteurDepart"))));
    }

    @Test
    @DisplayName("POST /bons-travail enregistre le bon saisi et redirige vers sa fiche")
    void creer_valide_redirige() throws Exception {
        when(clientApi.creer(any(BonTravailDTO.class))).thenReturn(bon0412(new BigDecimal("3104.50"), null));

        mvc.perform(post("/bons-travail").param("numBon", "0412").param("numInventaireMateriel", "MOI-01")
                        .param("idRedacteur", "2").param("dateBon", "2026-08-14").param("quantiteRealisee", "18.50")
                        .param("compteurDepart", "2323.0").param("compteurRetour", "2337.5")
                        .param("matriculeChauffeur", "S01").param("heuresChauffeur", "12.00")
                        .param("numReservation", ""))
                .andExpect(redirectedUrl("/bons-travail/0412"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "Le bon 0412 a été enregistré."));

        ArgumentCaptor<BonTravailDTO> envoye = ArgumentCaptor.forClass(BonTravailDTO.class);
        verify(clientApi).creer(envoye.capture());
        assertThat(envoye.getValue().dateBon()).isEqualTo(LocalDate.of(2026, 8, 14));
        assertThat(envoye.getValue().compteurRetour()).isEqualByComparingTo("2337.5");
        assertThat(envoye.getValue().heuresChauffeur()).isEqualByComparingTo("12.00");
        assertThat(envoye.getValue().montantHT()).isNull();
    }

    @Test
    @DisplayName("POST /bons-travail sans tarif pour l'année : bon enregistré, montant signalé non calculable")
    void creer_sansTarif_signale() throws Exception {
        when(clientApi.creer(any(BonTravailDTO.class))).thenReturn(bon0412(null, null));

        mvc.perform(post("/bons-travail").param("numBon", "0412"))
                .andExpect(redirectedUrl("/bons-travail/0412"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "Le bon 0412 a été enregistré. Montant HT non"
                        + " calculable : tarif de la catégorie ou taux du chauffeur manquant pour 2026."));
    }

    @Test
    @DisplayName("POST /bons-travail refusé (compteur de retour < départ, RG30) réaffiche la saisie et le message")
    void creer_refuse_reafficheFormulaire() throws Exception {
        when(clientApi.creer(any(BonTravailDTO.class))).thenThrow(new ErreurApiException(400,
                "Le compteur de retour doit être supérieur ou égal au compteur de départ (RG30)"));

        mvc.perform(post("/bons-travail").param("numBon", "0412").param("numInventaireMateriel", "MOI-01")
                        .param("compteurDepart", "2323.0").param("compteurRetour", "2300.0"))
                .andExpect(status().isOk())
                .andExpect(view().name("bons-travail/formulaire"))
                .andExpect(model().attribute(MessagesVue.ERREUR,
                        "Le compteur de retour doit être supérieur ou égal au compteur de départ (RG30)"))
                .andExpect(content().string(containsString("value=\"2300.0\"")))
                .andExpect(content().string(containsString("value=\"0412\"")));
    }

    @Test
    @DisplayName("GET /bons-travail/{num} affiche compteurs, chauffeur, unité de la catégorie et montant HT")
    void detail_afficheBon() throws Exception {
        when(clientApi.trouver("0412")).thenReturn(bon0412(new BigDecimal("3104.50"), null));

        mvc.perform(get("/bons-travail/0412"))
                .andExpect(status().isOk())
                .andExpect(view().name("bons-travail/detail"))
                .andExpect(content().string(containsString("18.50 hectare")))
                .andExpect(content().string(containsString("2323.0 h → 2337.5 h")))
                .andExpect(content().string(containsString("S01, 12.00 h facturées")))
                .andExpect(content().string(containsString("3 104,50 €")))
                .andExpect(content().string(containsString("R-0387")))
                .andExpect(content().string(containsString("Corriger")));
    }

    @Test
    @DisplayName("GET /bons-travail/{num} d'un bon facturé ne propose plus de le corriger ni de le supprimer (RG46)")
    void detail_facture_fige() throws Exception {
        when(clientApi.trouver("0412")).thenReturn(bon0412(new BigDecimal("3104.50"), "2026-0214"));

        mvc.perform(get("/bons-travail/0412"))
                .andExpect(content().string(containsString("Facturé (facture 2026-0214)")))
                .andExpect(content().string(containsString("ne peut plus être corrigé")))
                .andExpect(content().string(not(containsString("/bons-travail/0412/modifier"))));
    }

    @Test
    @DisplayName("GET /bons-travail/{num} sans montant explique pourquoi")
    void detail_sansMontant_explique() throws Exception {
        when(clientApi.trouver("0412")).thenReturn(bon0412(null, null));

        mvc.perform(get("/bons-travail/0412"))
                .andExpect(content().string(containsString("Non calculable")));
    }

    @Test
    @DisplayName("GET /bons-travail/{num} inconnu affiche la page d'erreur 404")
    void detail_inconnu_404() throws Exception {
        when(clientApi.trouver("9999")).thenThrow(new ErreurApiException(404, "Aucun bon de travail avec le numéro 9999"));

        mvc.perform(get("/bons-travail/9999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("erreur"));
    }

    @Test
    @DisplayName("correction : formulaire avec matériel et rédacteur figés, enregistrement, refus (RG46)")
    void modification_succesEtRefus() throws Exception {
        when(clientApi.trouver("0412")).thenReturn(bon0412(new BigDecimal("3104.50"), null));
        mvc.perform(get("/bons-travail/0412/modifier"))
                .andExpect(view().name("bons-travail/formulaire"))
                .andExpect(model().attribute("creation", false))
                .andExpect(content().string(containsString("Matériel utilisé (non modifiable)")));

        when(clientApi.modifier(eq("0412"), any(BonTravailDTO.class))).thenReturn(bon0412(new BigDecimal("3104.50"), null));
        mvc.perform(post("/bons-travail/0412").param("numInventaireMateriel", "MOI-01").param("quantiteRealisee", "19"))
                .andExpect(redirectedUrl("/bons-travail/0412"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "Le bon 0412 a été corrigé."));

        when(clientApi.modifier(eq("0412"), any(BonTravailDTO.class))).thenThrow(new ErreurApiException(409,
                "Le bon 0412 est facturé (facture 2026-0214) : il ne peut plus être modifié ni supprimé (RG46)"));
        mvc.perform(post("/bons-travail/0412").param("numInventaireMateriel", "MOI-01").param("quantiteRealisee", "19"))
                .andExpect(status().isOk())
                .andExpect(view().name("bons-travail/formulaire"))
                .andExpect(model().attribute(MessagesVue.ERREUR,
                        "Le bon 0412 est facturé (facture 2026-0214) : il ne peut plus être modifié ni supprimé (RG46)"));
    }

    @Test
    @DisplayName("POST /bons-travail/{num}/supprimer redirige vers la liste, ou vers la fiche si l'API refuse")
    void supprimer_succesEtRefus() throws Exception {
        mvc.perform(post("/bons-travail/0413/supprimer"))
                .andExpect(redirectedUrl("/bons-travail"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "Le bon 0413 a été supprimé."));

        doThrow(new ErreurApiException(409, "Le bon 0412 est facturé")).when(clientApi).supprimer("0412");
        mvc.perform(post("/bons-travail/0412/supprimer"))
                .andExpect(redirectedUrl("/bons-travail/0412"))
                .andExpect(flash().attribute(MessagesVue.ERREUR, "Le bon 0412 est facturé"));
    }

    @Test
    @DisplayName("totalHT additionne les montants connus seulement")
    void totalHT_ignoreLesNonChiffres() {
        assertThat(BonTravailVueController.totalHT(List.of(bon0412(new BigDecimal("10.25"), null),
                bon0412(null, null), bon0412(new BigDecimal("4.75"), null)))).isEqualByComparingTo("15.00");
        assertThat(BonTravailVueController.totalHT(List.of())).isEqualByComparingTo("0.00");
    }
}
