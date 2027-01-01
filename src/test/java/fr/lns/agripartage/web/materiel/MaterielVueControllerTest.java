package fr.lns.agripartage.web.materiel;

import fr.lns.agripartage.api.categorie.CategorieDTO;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.materiel.CoutEntretienDTO;
import fr.lns.agripartage.api.materiel.EtatMateriel;
import fr.lns.agripartage.api.materiel.MaterielDTO;
import fr.lns.agripartage.api.materiel.TypeMateriel;
import fr.lns.agripartage.web.categorie.CategorieClientApi;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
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

@WebMvcTest(MaterielVueController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(MaterielVueControllerTest.HorlogeFixe.class)
class MaterielVueControllerTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 20);
    private static final CategorieDTO MOISSONNEUSES = new CategorieDTO(1, "Moissonneuse-batteuse", UniteFacturation.HECTARE);
    private static final CategorieDTO CHARRUES = new CategorieDTO(2, "Charrue", UniteFacturation.HECTARE);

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
    private MaterielClientApi clientApi;

    @MockitoBean
    private CategorieClientApi categorieClientApi;

    private static MaterielDTO moissonneuse(EtatMateriel etat) {
        return new MaterielDTO("MOI-01", TypeMateriel.AUTOMOTEUR, "Moissonneuse 300 ch", "Claas", null,
                LocalDate.of(2020, 6, 1), new BigDecimal("250000.00"), etat, 1, 2, 300,
                new BigDecimal("2323.0"), "AB-123-CD", null, null);
    }

    private static MaterielDTO charrue() {
        return new MaterielDTO("CHA-01", TypeMateriel.OUTIL_ATTELE, "Charrue 5 corps", null, null, null, null,
                EtatMateriel.EN_PANNE, 2, 2, null, null, null, new BigDecimal("2.10"), 120);
    }

    @BeforeEach
    void categories() {
        when(categorieClientApi.lister()).thenReturn(List.of(MOISSONNEUSES, CHARRUES));
        when(categorieClientApi.trouver(1)).thenReturn(MOISSONNEUSES);
        when(categorieClientApi.trouver(2)).thenReturn(CHARRUES);
    }

    @Test
    @DisplayName("GET /materiels affiche le parc avec catégorie, état et type ; filtre par état")
    void lister_afficheParc() throws Exception {
        when(clientApi.lister(null)).thenReturn(List.of(moissonneuse(EtatMateriel.DISPONIBLE), charrue()));
        when(clientApi.lister(EtatMateriel.EN_PANNE)).thenReturn(List.of(charrue()));

        mvc.perform(get("/materiels"))
                .andExpect(status().isOk())
                .andExpect(view().name("materiels/liste"))
                .andExpect(model().attribute("materiels", hasSize(2)))
                .andExpect(content().string(containsString("Moissonneuse-batteuse")))
                .andExpect(content().string(containsString("outil attelé")))
                .andExpect(content().string(containsString("badge-conflit")));

        mvc.perform(get("/materiels").param("etat", "EN_PANNE"))
                .andExpect(model().attribute("etat", EtatMateriel.EN_PANNE))
                .andExpect(model().attribute("materiels", hasSize(1)));
    }

    @Test
    @DisplayName("GET /materiels/nouveau n'affiche que les champs de la famille choisie (RG9 à RG11)")
    void formulaireCreation_parType() throws Exception {
        mvc.perform(get("/materiels/nouveau").param("type", "OUTIL_ATTELE"))
                .andExpect(status().isOk())
                .andExpect(view().name("materiels/formulaire"))
                .andExpect(content().string(containsString("Nouvel outil attelé")))
                .andExpect(content().string(containsString("largeurTravailM")))
                .andExpect(content().string(not(containsString("compteurHoraire"))));

        mvc.perform(get("/materiels/nouveau"))
                .andExpect(content().string(containsString("Nouvel automoteur")))
                .andExpect(content().string(containsString("compteurHoraire")))
                .andExpect(content().string(not(containsString("largeurTravailM"))));
    }

    @Test
    @DisplayName("POST /materiels crée le matériel et envoie le type et les champs saisis")
    void creer_valide_redirige() throws Exception {
        when(clientApi.creer(any(MaterielDTO.class))).thenReturn(charrue());

        mvc.perform(post("/materiels").param("type", "OUTIL_ATTELE").param("numInventaire", "CHA-01")
                        .param("designation", "Charrue 5 corps").param("idCategorie", "2").param("idResponsable", "2")
                        .param("largeurTravailM", "2.10").param("puissanceMinCh", "120")
                        .param("dateAchat", "2021-03-15"))
                .andExpect(redirectedUrl("/materiels/CHA-01"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "Le matériel CHA-01 a été ajouté au parc."));

        ArgumentCaptor<MaterielDTO> envoye = ArgumentCaptor.forClass(MaterielDTO.class);
        verify(clientApi).creer(envoye.capture());
        assertThat(envoye.getValue().type()).isEqualTo(TypeMateriel.OUTIL_ATTELE);
        assertThat(envoye.getValue().largeurTravailM()).isEqualByComparingTo("2.10");
        assertThat(envoye.getValue().dateAchat()).isEqualTo(LocalDate.of(2021, 3, 15));
        assertThat(envoye.getValue().etat()).isNull();
    }

    @Test
    @DisplayName("POST /materiels refusé réaffiche le formulaire avec le message et la saisie")
    void creer_refuse_reafficheFormulaire() throws Exception {
        when(clientApi.creer(any(MaterielDTO.class))).thenThrow(new ErreurApiException(400,
                "Le numéro d'inventaire doit respecter le format XXX-NN (ex. MOI-01) : moi1"));

        mvc.perform(post("/materiels").param("type", "AUTOMOTEUR").param("numInventaire", "moi1")
                        .param("designation", "Moissonneuse"))
                .andExpect(status().isOk())
                .andExpect(view().name("materiels/formulaire"))
                .andExpect(model().attribute(MessagesVue.ERREUR,
                        "Le numéro d'inventaire doit respecter le format XXX-NN (ex. MOI-01) : moi1"))
                .andExpect(content().string(containsString("value=\"moi1\"")))
                .andExpect(content().string(containsString("Moissonneuse-batteuse")));
    }

    @Test
    @DisplayName("GET /materiels/{num} affiche la fiche et le coût d'entretien de l'année en cours")
    void detail_afficheFicheEtCout() throws Exception {
        when(clientApi.trouver("MOI-01")).thenReturn(moissonneuse(EtatMateriel.DISPONIBLE));
        when(clientApi.coutEntretien("MOI-01", 2026))
                .thenReturn(new CoutEntretienDTO("MOI-01", 2026, new BigDecimal("1420.50")));

        mvc.perform(get("/materiels/MOI-01"))
                .andExpect(status().isOk())
                .andExpect(view().name("materiels/detail"))
                .andExpect(model().attribute("annee", 2026))
                .andExpect(content().string(containsString("1 420,50 €")))
                .andExpect(content().string(containsString("AB-123-CD")))
                .andExpect(content().string(containsString("250 000,00 € HT")))
                .andExpect(content().string(containsString("Changer l'état")))
                .andExpect(content().string(containsString("/bons-travail/nouveau?numInventaire=MOI-01")));
    }

    @Test
    @DisplayName("GET /materiels/{num}?annee= calcule le coût d'une autre année ; un refus de l'API est affiché sur la fiche")
    void detail_coutAutreAnneeEtErreur() throws Exception {
        when(clientApi.trouver("CHA-01")).thenReturn(charrue());
        when(clientApi.coutEntretien("CHA-01", 2025)).thenThrow(new ErreurApiException(409,
                "Aucun taux horaire pour le salarié S02 en 2025"));

        mvc.perform(get("/materiels/CHA-01").param("annee", "2025"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("annee", 2025))
                .andExpect(model().attribute("erreurCout", "Aucun taux horaire pour le salarié S02 en 2025"))
                .andExpect(content().string(containsString("2.10 m")));
    }

    @Test
    @DisplayName("GET /materiels/{num} d'un matériel réformé ne propose plus de changer l'état (RG13)")
    void detail_reforme_sansChangementEtat() throws Exception {
        when(clientApi.trouver("MOI-01")).thenReturn(moissonneuse(EtatMateriel.REFORME));
        when(clientApi.coutEntretien("MOI-01", 2026))
                .thenReturn(new CoutEntretienDTO("MOI-01", 2026, BigDecimal.ZERO));

        mvc.perform(get("/materiels/MOI-01"))
                .andExpect(content().string(not(containsString("Enregistrer l'état"))))
                .andExpect(content().string(not(containsString("/bons-travail/nouveau"))))
                .andExpect(content().string(containsString("Matériel réformé")));
    }

    @Test
    @DisplayName("GET /materiels/{num} inconnu affiche la page d'erreur 404")
    void detail_inconnu_404() throws Exception {
        when(clientApi.trouver("XXX-99"))
                .thenThrow(new ErreurApiException(404, "Aucun matériel avec le numéro XXX-99"));

        mvc.perform(get("/materiels/XXX-99"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("erreur"));
    }

    @Test
    @DisplayName("modification : formulaire pré-rempli, enregistrement, refus (compteur en baisse, RG15)")
    void modification_succesEtRefus() throws Exception {
        when(clientApi.trouver("MOI-01")).thenReturn(moissonneuse(EtatMateriel.DISPONIBLE));
        mvc.perform(get("/materiels/MOI-01/modifier"))
                .andExpect(view().name("materiels/formulaire"))
                .andExpect(model().attribute("creation", false))
                .andExpect(content().string(containsString("ne peut qu'augmenter")));

        when(clientApi.modifier(eq("MOI-01"), any(MaterielDTO.class))).thenReturn(moissonneuse(EtatMateriel.DISPONIBLE));
        mvc.perform(post("/materiels/MOI-01").param("type", "AUTOMOTEUR").param("compteurHoraire", "2400.0"))
                .andExpect(redirectedUrl("/materiels/MOI-01"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "Le matériel MOI-01 a été modifié."));

        when(clientApi.modifier(eq("MOI-01"), any(MaterielDTO.class))).thenThrow(new ErreurApiException(400,
                "Le compteur horaire ne peut qu'augmenter (RG15)"));
        mvc.perform(post("/materiels/MOI-01").param("type", "AUTOMOTEUR").param("compteurHoraire", "10.0"))
                .andExpect(status().isOk())
                .andExpect(view().name("materiels/formulaire"))
                .andExpect(model().attribute(MessagesVue.ERREUR, "Le compteur horaire ne peut qu'augmenter (RG15)"));
    }

    @Test
    @DisplayName("POST /materiels/{num}/etat change l'état, ou affiche le refus de l'API (RG13)")
    void changerEtat_succesEtRefus() throws Exception {
        when(clientApi.changerEtat("MOI-01", EtatMateriel.EN_PANNE)).thenReturn(moissonneuse(EtatMateriel.EN_PANNE));
        mvc.perform(post("/materiels/MOI-01/etat").param("etat", "EN_PANNE"))
                .andExpect(redirectedUrl("/materiels/MOI-01"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "Le matériel MOI-01 est maintenant « en panne »."));

        when(clientApi.changerEtat("MOI-02", EtatMateriel.DISPONIBLE)).thenThrow(new ErreurApiException(409,
                "Le matériel MOI-02 est réformé : son état ne peut plus changer (RG13)"));
        mvc.perform(post("/materiels/MOI-02/etat").param("etat", "DISPONIBLE"))
                .andExpect(redirectedUrl("/materiels/MOI-02"))
                .andExpect(flash().attribute(MessagesVue.ERREUR,
                        "Le matériel MOI-02 est réformé : son état ne peut plus changer (RG13)"));
    }

    @Test
    @DisplayName("POST /materiels/{num}/supprimer redirige vers le parc, ou vers la fiche si le matériel a servi")
    void supprimer_succesEtRefus() throws Exception {
        mvc.perform(post("/materiels/CHA-01/supprimer"))
                .andExpect(redirectedUrl("/materiels"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "Le matériel CHA-01 a été supprimé."));

        doThrow(new ErreurApiException(409, "Le matériel MOI-01 a des réservations ou des interventions"))
                .when(clientApi).supprimer("MOI-01");
        mvc.perform(post("/materiels/MOI-01/supprimer"))
                .andExpect(redirectedUrl("/materiels/MOI-01"))
                .andExpect(flash().attribute(MessagesVue.ERREUR, "Le matériel MOI-01 a des réservations ou des interventions"));
    }
}
