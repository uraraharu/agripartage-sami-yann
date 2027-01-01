package fr.lns.agripartage.web.facture;

import fr.lns.agripartage.api.facture.StatutFacture;
import fr.lns.agripartage.web.bontravail.BonTravailClientApi;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import fr.lns.agripartage.web.exploitation.ExploitationClientApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import static fr.lns.agripartage.web.facture.DonneesFacture.SIRET_EARL;
import static fr.lns.agripartage.web.facture.DonneesFacture.SIRET_GAEC;
import static fr.lns.agripartage.web.facture.DonneesFacture.bon0398;
import static fr.lns.agripartage.web.facture.DonneesFacture.bon0412;
import static fr.lns.agripartage.web.facture.DonneesFacture.earl;
import static fr.lns.agripartage.web.facture.DonneesFacture.facture;
import static fr.lns.agripartage.web.facture.DonneesFacture.facture2026_0214;
import static fr.lns.agripartage.web.facture.DonneesFacture.gaec;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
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

@WebMvcTest(FactureVueController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(FactureVueControllerTest.HorlogeFixe.class)
class FactureVueControllerTest {

    /** Date du jour des tests : 17/10/2026, soit 12 jours après l'échéance du 05/10/2026. */
    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 10, 17);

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
    private FactureClientApi factures;

    @MockitoBean
    private ExploitationClientApi exploitations;

    @MockitoBean
    private BonTravailClientApi bons;

    @BeforeEach
    void preparer() {
        // Les mocks ne sont pas réinitialisés automatiquement entre les tests des classes @Nested.
        reset(factures, exploitations, bons);
        when(exploitations.lister()).thenReturn(List.of(gaec(), earl()));
        when(exploitations.trouver(SIRET_GAEC)).thenReturn(gaec());
        when(bons.trouver("0398")).thenReturn(bon0398());
        when(bons.trouver("0412")).thenReturn(bon0412());
    }

    @Nested
    @DisplayName("Liste et retards")
    class Liste {

        @Test
        @DisplayName("GET /factures : toutes les factures avec la raison sociale, les montants et les statuts")
        void lister_toutes() throws Exception {
            when(factures.lister(null)).thenReturn(List.of(
                    facture2026_0214(StatutFacture.EN_RETARD, null),
                    facture("2026-0215", SIRET_EARL, StatutFacture.PAYEE)));

            mvc.perform(get("/factures"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("facture/liste"))
                    .andExpect(model().attribute("lignes", hasSize(2)))
                    .andExpect(model().attribute("nbEnRetard", 1L))
                    .andExpect(content().string(containsString("GAEC des Trois Chênes")))
                    .andExpect(content().string(containsString("EARL du Moulin")))
                    .andExpect(content().string(containsString("3 725,40 €")))
                    .andExpect(content().string(containsString("août 2026")))
                    .andExpect(content().string(containsString("12 j")))
                    .andExpect(content().string(containsString("statut-en_retard")));
        }

        @Test
        @DisplayName("GET /factures?statut=EN_RETARD : seulement les retards")
        void lister_retards() throws Exception {
            when(factures.lister(null)).thenReturn(List.of(
                    facture2026_0214(StatutFacture.EN_RETARD, null),
                    facture("2026-0215", SIRET_EARL, StatutFacture.PAYEE)));

            mvc.perform(get("/factures").param("statut", "EN_RETARD"))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("lignes", hasSize(1)))
                    .andExpect(content().string(containsString("Factures en retard")))
                    .andExpect(content().string(not(containsString("2026-0215"))));
        }

        @Test
        @DisplayName("GET /factures?siret=… : filtre transmis à l'API ; aucune facture → message")
        void lister_parExploitation_vide() throws Exception {
            when(factures.lister(SIRET_EARL)).thenReturn(List.of());

            mvc.perform(get("/factures").param("siret", SIRET_EARL))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("siret", SIRET_EARL))
                    .andExpect(content().string(containsString("Aucune facture ne correspond")));
        }
    }

    @Nested
    @DisplayName("Génération de la facture du mois")
    class Generation {

        @Test
        @DisplayName("GET : formulaire avec la liste des exploitations, mois précédent proposé")
        void formulaire() throws Exception {
            mvc.perform(get("/factures/generation"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("facture/generation"))
                    .andExpect(content().string(containsString("GAEC des Trois Chênes (81234567800019)")))
                    .andExpect(content().string(containsString("value=\"2026-09\"")));
        }

        @Test
        @DisplayName("POST valide : génération par l'API puis redirection vers le détail avec confirmation")
        void generer_valide_redirige() throws Exception {
            when(factures.generer(SIRET_GAEC, YearMonth.of(2026, 8), LocalDate.of(2026, 9, 5)))
                    .thenReturn(facture2026_0214(StatutFacture.EMISE, null));

            mvc.perform(post("/factures/generation")
                            .param("siret", SIRET_GAEC).param("mois", "2026-08").param("dateEmission", "2026-09-05"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/factures/2026-0214"))
                    .andExpect(flash().attribute(MessagesVue.SUCCES, "Facture 2026-0214 générée"));
        }

        @Test
        @DisplayName("POST sans date d'émission : null transmis, l'API prend la date du jour")
        void generer_sansDateEmission() throws Exception {
            when(factures.generer(SIRET_GAEC, YearMonth.of(2026, 8), null))
                    .thenReturn(facture2026_0214(StatutFacture.EMISE, null));

            mvc.perform(post("/factures/generation").param("siret", SIRET_GAEC).param("mois", "2026-08")
                            .param("dateEmission", ""))
                    .andExpect(redirectedUrl("/factures/2026-0214"));
        }

        @Test
        @DisplayName("POST sans exploitation : formulaire réaffiché, API non appelée")
        void generer_sansExploitation_reaffiche() throws Exception {
            mvc.perform(post("/factures/generation").param("siret", "").param("mois", "2026-08"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("facture/generation"))
                    .andExpect(model().attribute(MessagesVue.ERREUR,
                            GenerationFactureFormulaire.MESSAGE_EXPLOITATION_ABSENTE))
                    .andExpect(content().string(containsString("value=\"2026-08\"")));
            verify(factures, never()).generer(any(), any(), any());
        }

        @Test
        @DisplayName("POST avec un mois illisible : formulaire réaffiché avec un message clair")
        void generer_moisIllisible_reaffiche() throws Exception {
            mvc.perform(post("/factures/generation").param("siret", SIRET_GAEC).param("mois", "août"))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute(MessagesVue.ERREUR, FactureVueController.MESSAGE_SAISIE_ILLISIBLE));
            verify(factures, never()).generer(any(), any(), any());
        }

        @Test
        @DisplayName("POST refusé par l'API (409, RG45) : formulaire réaffiché avec la saisie et le message de l'API")
        void generer_refuseParLApi_reaffiche() throws Exception {
            when(factures.generer(SIRET_GAEC, YearMonth.of(2026, 8), null))
                    .thenThrow(new ErreurApiException(409, "L'exploitation a déjà une facture pour 2026-08 (RG45)"));

            mvc.perform(post("/factures/generation").param("siret", SIRET_GAEC).param("mois", "2026-08"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("facture/generation"))
                    .andExpect(content().string(containsString("L&#39;exploitation a déjà une facture pour 2026-08 (RG45)")))
                    .andExpect(content().string(containsString("value=\"2026-08\"")))
                    .andExpect(content().string(containsString("value=\"81234567800019\" selected=\"selected\"")));
        }

        @Test
        @DisplayName("POST avec une erreur 5xx de l'API : page d'erreur commune (502)")
        void generer_erreurServeur_pageErreur() throws Exception {
            when(factures.generer(any(), any(), any())).thenThrow(new ErreurApiException(500, "Panne"));

            mvc.perform(post("/factures/generation").param("siret", SIRET_GAEC).param("mois", "2026-08"))
                    .andExpect(status().isBadGateway())
                    .andExpect(view().name("erreur"));
        }
    }

    @Nested
    @DisplayName("Détail et paiement")
    class Detail {

        @Test
        @DisplayName("GET /factures/{num} : exploitation, bons, franchises et totaux de la facture 2026-0214")
        void detail_facture2026_0214() throws Exception {
            when(factures.trouver("2026-0214")).thenReturn(facture2026_0214(StatutFacture.EN_RETARD, null));

            mvc.perform(get("/factures/2026-0214"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("facture/detail"))
                    .andExpect(model().attribute("bons", hasSize(2)))
                    .andExpect(model().attribute("joursRetard", 12L))
                    .andExpect(content().string(containsString("GAEC des Trois Chênes")))
                    .andExpect(content().string(containsString("MOI-01")))
                    .andExpect(content().string(containsString("2 553,00 €")))
                    .andExpect(content().string(containsString("150,00 €")))
                    .andExpect(content().string(containsString("3 104,50 €")))
                    .andExpect(content().string(containsString("TVA 20 %")))
                    .andExpect(content().string(containsString("620,90 €")))
                    .andExpect(content().string(containsString("3 725,40 €")))
                    .andExpect(content().string(containsString("12 jours")))
                    .andExpect(content().string(containsString("Enregistrer le paiement")))
                    .andExpect(content().string(containsString("value=\"2026-10-17\"")));
        }

        @Test
        @DisplayName("GET d'une facture payée : date de paiement affichée, plus de formulaire de paiement")
        void detail_payee_sansFormulaire() throws Exception {
            when(factures.trouver("2026-0214"))
                    .thenReturn(facture2026_0214(StatutFacture.PAYEE, LocalDate.of(2026, 9, 20)));

            mvc.perform(get("/factures/2026-0214"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("20/09/2026")))
                    .andExpect(content().string(not(containsString("Enregistrer le paiement"))));
        }

        @Test
        @DisplayName("GET d'une facture inconnue : page d'erreur 404 avec le message de l'API")
        void detail_inconnue_404() throws Exception {
            when(factures.trouver("2026-9999"))
                    .thenThrow(new ErreurApiException(404, "Aucune facture avec le numéro 2026-9999"));

            mvc.perform(get("/factures/2026-9999"))
                    .andExpect(status().isNotFound())
                    .andExpect(view().name("erreur"))
                    .andExpect(content().string(containsString("Aucune facture avec le numéro 2026-9999")));
        }

        @Test
        @DisplayName("POST paiement valide : enregistré par l'API puis redirection avec confirmation")
        void payer_valide_redirige() throws Exception {
            mvc.perform(post("/factures/2026-0214/paiement").param("datePaiement", "2026-10-17"))
                    .andExpect(redirectedUrl("/factures/2026-0214"))
                    .andExpect(flash().attribute(MessagesVue.SUCCES, "Paiement de la facture 2026-0214 enregistré"));
            verify(factures).enregistrerPaiement("2026-0214", AUJOURDHUI);
        }

        @Test
        @DisplayName("POST paiement sans date : détail réaffiché, API non appelée")
        void payer_sansDate_reaffiche() throws Exception {
            when(factures.trouver("2026-0214")).thenReturn(facture2026_0214(StatutFacture.EMISE, null));

            mvc.perform(post("/factures/2026-0214/paiement").param("datePaiement", ""))
                    .andExpect(status().isOk())
                    .andExpect(view().name("facture/detail"))
                    .andExpect(model().attribute(MessagesVue.ERREUR, PaiementFormulaire.MESSAGE_DATE_ABSENTE));
            verify(factures, never()).enregistrerPaiement(any(), any());
        }

        @Test
        @DisplayName("POST paiement refusé par l'API (400) : détail réaffiché avec la date saisie et le message")
        void payer_refuseParLApi_reaffiche() throws Exception {
            when(factures.trouver("2026-0214")).thenReturn(facture2026_0214(StatutFacture.EMISE, null));
            when(factures.enregistrerPaiement(eq("2026-0214"), any())).thenThrow(new ErreurApiException(400,
                    "La date de paiement (2026-09-01) ne peut pas précéder l'émission (2026-09-05)"));

            mvc.perform(post("/factures/2026-0214/paiement").param("datePaiement", "2026-09-01"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("facture/detail"))
                    .andExpect(content().string(containsString("ne peut pas précéder l&#39;émission")))
                    .andExpect(content().string(containsString("value=\"2026-09-01\"")));
        }
    }
}
