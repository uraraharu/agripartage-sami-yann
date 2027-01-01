package fr.lns.agripartage.web.atelier;

import fr.lns.agripartage.api.intervention.InterventionDTO;
import fr.lns.agripartage.api.intervention.TypeIntervention;
import fr.lns.agripartage.api.intervention.UtilisationPieceDTO;
import fr.lns.agripartage.api.piece.PieceDTO;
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
import static org.mockito.Mockito.doNothing;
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

@WebMvcTest(InterventionVueController.class)
@AutoConfigureMockMvc(addFilters = false)
class InterventionVueControllerTest {

    private static final InterventionDTO INT_01 = new InterventionDTO(
            "INT-01", LocalDate.of(2026, 4, 10), TypeIntervention.ENTRETIEN_PREVENTIF,
            new BigDecimal("2.50"), "Vidange et graissage", "TRAC-01", "SAL-01",
            null, null, new BigDecimal("30.00"), new BigDecimal("62.50"), new BigDecimal("92.50"));

    private static final UtilisationPieceDTO UTIL_01 = new UtilisationPieceDTO(
            "FILT-01", "Filtre à huile", 2, new BigDecimal("15.00"), new BigDecimal("30.00"));

    private static final PieceDTO PIECE_01 = new PieceDTO(
            "FILT-01", "Filtre à huile", new BigDecimal("15.00"), 10);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InterventionClientApi interventionClient;

    @MockitoBean
    private PieceClientApi pieceClient;

    @Test
    @DisplayName("GET /interventions affiche la liste filtrable des interventions")
    void listeInterventions() throws Exception {
        when(interventionClient.lister("TRAC-01")).thenReturn(List.of(INT_01));

        mockMvc.perform(get("/interventions").param("numInventaire", "TRAC-01"))
                .andExpect(status().isOk())
                .andExpect(view().name("interventions/liste"))
                .andExpect(model().attribute("interventions", hasSize(1)))
                .andExpect(model().attribute("numInventaire", "TRAC-01"))
                .andExpect(content().string(containsString("INT-01")))
                .andExpect(content().string(containsString("92,50")));
    }

    @Test
    @DisplayName("GET /interventions/{numFiche} affiche le détail, les coûts et les pièces utilisées")
    void detailIntervention() throws Exception {
        when(interventionClient.trouver("INT-01")).thenReturn(INT_01);
        when(interventionClient.listerPieces("INT-01")).thenReturn(List.of(UTIL_01));
        when(pieceClient.lister()).thenReturn(List.of(PIECE_01));

        mockMvc.perform(get("/interventions/INT-01"))
                .andExpect(status().isOk())
                .andExpect(view().name("interventions/detail"))
                .andExpect(content().string(containsString("Vidange et graissage")))
                .andExpect(content().string(containsString("Filtre à huile")))
                .andExpect(content().string(containsString("62,50")))
                .andExpect(content().string(containsString("92,50")));
    }

    @Test
    @DisplayName("POST /interventions valide redirige vers la fiche, erreur API réaffiche le formulaire")
    void creationInterventionEtErreurApi() throws Exception {
        when(interventionClient.creer(any())).thenReturn(INT_01);

        mockMvc.perform(post("/interventions")
                        .param("numFicheAtelier", "INT-01")
                        .param("dateIntervention", "2026-04-10")
                        .param("type", "ENTRETIEN_PREVENTIF")
                        .param("numInventaireMateriel", "TRAC-01")
                        .param("matriculeSalarie", "SAL-01")
                        .param("dureeHeures", "2.5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/interventions/INT-01"))
                .andExpect(flash().attributeExists(MessagesVue.SUCCES));

        when(interventionClient.creer(any()))
                .thenThrow(new ErreurApiException(400,
                        "Le bon de travail est obligatoire pour une réparation après casse"));

        mockMvc.perform(post("/interventions")
                        .param("numFicheAtelier", "INT-02")
                        .param("type", "REPARATION_CASSE"))
                .andExpect(status().isOk())
                .andExpect(view().name("interventions/formulaire"))
                .andExpect(model().attribute(MessagesVue.ERREUR,
                        "Le bon de travail est obligatoire pour une réparation après casse"))
                .andExpect(content().string(containsString("INT-02")));
    }

    @Test
    @DisplayName("POST ajout, modification de quantité et retrait de pièce sur une intervention")
    void gestionPiecesIntervention() throws Exception {
        when(interventionClient.ajouterPiece(eq("INT-01"), any())).thenReturn(UTIL_01);

        mockMvc.perform(post("/interventions/INT-01/pieces")
                        .param("refFournisseur", "FILT-01")
                        .param("quantiteUtilisee", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/interventions/INT-01"))
                .andExpect(flash().attributeExists(MessagesVue.SUCCES));

        when(interventionClient.ajouterPiece(eq("INT-01"), any()))
                .thenThrow(new ErreurApiException(409, "Stock insuffisant"));
        when(interventionClient.trouver("INT-01")).thenReturn(INT_01);
        when(interventionClient.listerPieces("INT-01")).thenReturn(List.of(UTIL_01));
        when(pieceClient.lister()).thenReturn(List.of(PIECE_01));

        mockMvc.perform(post("/interventions/INT-01/pieces")
                        .param("refFournisseur", "FILT-01")
                        .param("quantiteUtilisee", "99"))
                .andExpect(status().isOk())
                .andExpect(view().name("interventions/detail"))
                .andExpect(model().attribute(MessagesVue.ERREUR, "Stock insuffisant"));

        when(interventionClient.modifierQuantitePiece(eq("INT-01"), eq("FILT-01"), any())).thenReturn(UTIL_01);
        mockMvc.perform(post("/interventions/INT-01/pieces/FILT-01")
                        .param("quantiteUtilisee", "3"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/interventions/INT-01"))
                .andExpect(flash().attributeExists(MessagesVue.SUCCES));

        doNothing().when(interventionClient).retirerPiece("INT-01", "FILT-01");
        mockMvc.perform(post("/interventions/INT-01/pieces/FILT-01/retirer"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/interventions/INT-01"))
                .andExpect(flash().attributeExists(MessagesVue.SUCCES));

        verify(interventionClient).retirerPiece("INT-01", "FILT-01");
    }

    @Test
    @DisplayName("POST /interventions/{numFiche}/supprimer supprime et redirige vers la liste")
    void suppressionIntervention() throws Exception {
        doNothing().when(interventionClient).supprimer("INT-01");

        mockMvc.perform(post("/interventions/INT-01/supprimer"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/interventions"))
                .andExpect(flash().attributeExists(MessagesVue.SUCCES));
    }
}
