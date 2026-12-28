package fr.lns.agripartage.web.atelier;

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
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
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

@WebMvcTest(PieceVueController.class)
@AutoConfigureMockMvc(addFilters = false)
class PieceVueControllerTest {

    private static final PieceDTO PIECE_01 = new PieceDTO(
            "FILT-01", "Filtre à huile", new BigDecimal("15.00"), 12);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PieceClientApi pieceClient;

    @Test
    @DisplayName("GET /pieces affiche le catalogue et le niveau de stock")
    void listePieces() throws Exception {
        when(pieceClient.lister()).thenReturn(List.of(PIECE_01));

        mockMvc.perform(get("/pieces"))
                .andExpect(status().isOk())
                .andExpect(view().name("pieces/liste"))
                .andExpect(model().attribute("pieces", hasSize(1)))
                .andExpect(content().string(containsString("FILT-01")))
                .andExpect(content().string(containsString("Filtre à huile")))
                .andExpect(content().string(containsString("12")));
    }

    @Test
    @DisplayName("POST /pieces valide redirige, erreur API réaffiche le formulaire")
    void creationPieceEtErreurApi() throws Exception {
        when(pieceClient.creer(any())).thenReturn(PIECE_01);

        mockMvc.perform(post("/pieces")
                        .param("refFournisseur", "FILT-01")
                        .param("libelle", "Filtre à huile")
                        .param("prixUnitaire", "15.00")
                        .param("quantiteStock", "12"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pieces"))
                .andExpect(flash().attributeExists(MessagesVue.SUCCES));

        when(pieceClient.creer(any()))
                .thenThrow(new ErreurApiException(409, "Une pièce avec la référence FILT-01 existe déjà"));

        mockMvc.perform(post("/pieces")
                        .param("refFournisseur", "FILT-01")
                        .param("libelle", "Filtre"))
                .andExpect(status().isOk())
                .andExpect(view().name("pieces/formulaire"))
                .andExpect(model().attribute(MessagesVue.ERREUR, "Une pièce avec la référence FILT-01 existe déjà"))
                .andExpect(content().string(containsString("FILT-01")));
    }

    @Test
    @DisplayName("POST /pieces/{ref}/reapprovisionner met à jour le stock ou remonte l'erreur")
    void reapprovisionnementPiece() throws Exception {
        PieceDTO reappro = new PieceDTO("FILT-01", "Filtre à huile", new BigDecimal("15.00"), 17);
        when(pieceClient.reapprovisionner("FILT-01", 5)).thenReturn(reappro);

        mockMvc.perform(post("/pieces/FILT-01/reapprovisionner").param("quantite", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pieces"))
                .andExpect(flash().attributeExists(MessagesVue.SUCCES));

        when(pieceClient.reapprovisionner("FILT-01", -1))
                .thenThrow(new ErreurApiException(400, "Quantité invalide"));

        mockMvc.perform(post("/pieces/FILT-01/reapprovisionner").param("quantite", "-1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pieces"))
                .andExpect(flash().attribute(MessagesVue.ERREUR, "Quantité invalide"));
    }

    @Test
    @DisplayName("GET modifier, POST modifier et POST supprimer une pièce")
    void modificationEtSuppressionPiece() throws Exception {
        when(pieceClient.trouver("FILT-01")).thenReturn(PIECE_01);
        mockMvc.perform(get("/pieces/FILT-01/modifier"))
                .andExpect(status().isOk())
                .andExpect(view().name("pieces/formulaire"))
                .andExpect(content().string(containsString("Filtre &agrave; huile")));

        when(pieceClient.modifier(any(), any())).thenReturn(PIECE_01);
        mockMvc.perform(post("/pieces/FILT-01")
                        .param("libelle", "Filtre à huile renforcé")
                        .param("prixUnitaire", "18.00")
                        .param("quantiteStock", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pieces"))
                .andExpect(flash().attributeExists(MessagesVue.SUCCES));

        doNothing().when(pieceClient).supprimer("FILT-01");
        mockMvc.perform(post("/pieces/FILT-01/supprimer"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/pieces"))
                .andExpect(flash().attributeExists(MessagesVue.SUCCES));

        verify(pieceClient).supprimer("FILT-01");
    }
}
