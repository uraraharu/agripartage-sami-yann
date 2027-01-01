package fr.lns.agripartage.api.piece;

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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PieceController.class)
@AutoConfigureMockMvc(addFilters = false)
class PieceControllerTest {

    private static final String REF = "84455012";
    private static final String JSON_CREATION = """
            {"refFournisseur":"84455012","libelle":"Courroie d'entraînement",
             "prixUnitaire":186.40,"quantiteStock":5}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PieceService service;

    private static Piece piece() {
        return new Piece(REF, "Courroie d'entraînement", new BigDecimal("186.40"), 5);
    }

    @Test
    @DisplayName("GET liste renvoie les pièces en JSON")
    void lister_renvoie200() throws Exception {
        when(service.lister()).thenReturn(List.of(piece()));

        mvc.perform(get("/api/pieces"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].refFournisseur").value(REF))
                .andExpect(jsonPath("$[0].libelle").value("Courroie d'entraînement"))
                .andExpect(jsonPath("$[0].prixUnitaire").value(186.40))
                .andExpect(jsonPath("$[0].quantiteStock").value(5));
    }

    @Test
    @DisplayName("GET d'une référence inconnue renvoie 404 avec un message")
    void trouver_inconnue_renvoie404() throws Exception {
        when(service.trouver(REF)).thenThrow(new RessourceIntrouvableException("Aucune pièce avec la référence " + REF));

        mvc.perform(get("/api/pieces/" + REF))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statut").value(404))
                .andExpect(jsonPath("$.message").value("Aucune pièce avec la référence " + REF));
    }

    @Test
    @DisplayName("POST valide renvoie 201 et l'emplacement de la ressource")
    void creer_valide_renvoie201() throws Exception {
        when(service.creer(any(PieceDTO.class))).thenReturn(piece());

        mvc.perform(post("/api/pieces").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/pieces/" + REF))
                .andExpect(jsonPath("$.refFournisseur").value(REF))
                .andExpect(jsonPath("$.quantiteStock").value(5));
    }

    @Test
    @DisplayName("POST avec donnée invalide renvoie 400 avec le message de l'entité")
    void creer_invalide_renvoie400() throws Exception {
        when(service.creer(any(PieceDTO.class)))
                .thenThrow(new IllegalArgumentException("La quantité en stock ne peut pas être négative (RG44)"));

        mvc.perform(post("/api/pieces").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La quantité en stock ne peut pas être négative (RG44)"));
    }

    @Test
    @DisplayName("POST d'une référence existante renvoie 409")
    void creer_doublon_renvoie409() throws Exception {
        when(service.creer(any(PieceDTO.class)))
                .thenThrow(new IllegalStateException("Une pièce avec la référence " + REF + " existe déjà"));

        mvc.perform(post("/api/pieces").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("POST avec JSON illisible renvoie 400")
    void creer_jsonIllisible_renvoie400() throws Exception {
        mvc.perform(post("/api/pieces").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refFournisseur\":\"84455012\",\"prixUnitaire\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Requête illisible : vérifiez le format JSON et les valeurs des champs"));
    }

    @Test
    @DisplayName("PUT renvoie la pièce modifiée")
    void modifier_renvoie200() throws Exception {
        when(service.modifier(eq(REF), any(PieceDTO.class))).thenReturn(piece());

        mvc.perform(put("/api/pieces/" + REF).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"libelle\":\"Courroie d'entraînement\",\"prixUnitaire\":186.40,\"quantiteStock\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refFournisseur").value(REF));
    }

    @Test
    @DisplayName("PUT reapprovisionner renvoie la pièce avec le stock mis à jour")
    void reapprovisionner_renvoie200() throws Exception {
        Piece miseAJour = piece();
        miseAJour.reapprovisionner(3);
        when(service.reapprovisionner(REF, 3)).thenReturn(miseAJour);

        mvc.perform(put("/api/pieces/" + REF + "/reapprovisionner").param("quantite", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantiteStock").value(8));
    }

    @Test
    @DisplayName("DELETE renvoie 204, ou 404 si la pièce n'existe pas")
    void supprimer_renvoie204ou404() throws Exception {
        mvc.perform(delete("/api/pieces/" + REF)).andExpect(status().isNoContent());
        verify(service).supprimer(REF);

        doThrow(new RessourceIntrouvableException("Aucune pièce avec la référence INCONNUE"))
                .when(service).supprimer("INCONNUE");
        mvc.perform(delete("/api/pieces/INCONNUE")).andExpect(status().isNotFound());
    }
}
