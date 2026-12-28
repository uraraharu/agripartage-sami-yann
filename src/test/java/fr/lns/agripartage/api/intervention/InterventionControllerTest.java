package fr.lns.agripartage.api.intervention;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.piece.Piece;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InterventionController.class)
@AutoConfigureMockMvc(addFilters = false)
class InterventionControllerTest {

    private static final String NUM_FICHE = "A-2026-087";
    private static final String JSON_CASSE = """
            {"numFicheAtelier":"A-2026-087","dateIntervention":"2026-08-16","type":"REPARATION_CASSE",
             "dureeHeures":3.5,"description":"Remplacement courroie","numInventaireMateriel":"MOI-01",
             "matriculeSalarie":"S03","numBonTravail":"0412","montantFranchise":150.00}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private InterventionService service;

    private static Intervention casse() {
        Exploitation gaec = new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
        Personne paul = new Personne("Faure", "Paul", gaec);
        Personne jean = new Personne("Peyrat", "Jean", gaec);
        Categorie cat = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        Automoteur moi = new Automoteur("MOI-01", "Moissonneuse", cat, paul, 300, new BigDecimal("2314.5"));
        Salarie kevin = new Salarie("S03", "Faure", "Kévin", Poste.MECANICIEN_ATELIER);
        kevin.ajouterTauxHoraire(2026, new BigDecimal("28.00"));
        BonTravail bon = new BonTravail("0412", moi, jean, LocalDate.of(2026, 8, 14),
                new BigDecimal("18.5"), new BigDecimal("2314.5"), new BigDecimal("2323.0"));
        Intervention intervention = new Intervention(NUM_FICHE, moi, kevin, LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), bon, new BigDecimal("150.00"));
        intervention.setDescription("Remplacement courroie");
        intervention.utiliserPiece(new Piece("84455012", "Courroie", new BigDecimal("186.40"), 3), 1);
        return intervention;
    }

    @Test
    @DisplayName("GET liste et filtre par matériel renvoient les interventions en JSON")
    void lister_renvoie200() throws Exception {
        when(service.lister()).thenReturn(List.of(casse()));
        when(service.listerParMateriel("MOI-01")).thenReturn(List.of(casse()));

        mvc.perform(get("/api/interventions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numFicheAtelier").value(NUM_FICHE))
                .andExpect(jsonPath("$[0].numBonTravail").value("0412"))
                .andExpect(jsonPath("$[0].montantFranchise").value(150.00))
                .andExpect(jsonPath("$[0].coutPieces").value(186.40))
                .andExpect(jsonPath("$[0].coutMainOeuvre").value(98.00))
                .andExpect(jsonPath("$[0].coutTotal").value(284.40));

        mvc.perform(get("/api/interventions").param("numInventaire", "MOI-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numInventaireMateriel").value("MOI-01"));
    }

    @Test
    @DisplayName("GET d'une fiche inconnue renvoie 404")
    void trouver_inconnue_renvoie404() throws Exception {
        when(service.trouver(NUM_FICHE))
                .thenThrow(new RessourceIntrouvableException("Aucune intervention avec le numéro " + NUM_FICHE));

        mvc.perform(get("/api/interventions/" + NUM_FICHE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statut").value(404));
    }

    @Test
    @DisplayName("POST valide renvoie 201 et l'emplacement de la ressource")
    void creer_valide_renvoie201() throws Exception {
        when(service.creer(any(InterventionDTO.class))).thenReturn(casse());

        mvc.perform(post("/api/interventions").contentType(MediaType.APPLICATION_JSON).content(JSON_CASSE))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/interventions/" + NUM_FICHE))
                .andExpect(jsonPath("$.type").value("REPARATION_CASSE"))
                .andExpect(jsonPath("$.coutMainOeuvre").value(98.00));
    }

    @Test
    @DisplayName("POST avec donnée invalide ou type inconnu renvoie 400")
    void creer_invalide_renvoie400() throws Exception {
        when(service.creer(any(InterventionDTO.class)))
                .thenThrow(new IllegalArgumentException(
                        "Une réparation après casse doit être rattachée au bon de travail concerné (RG40)"));

        mvc.perform(post("/api/interventions").contentType(MediaType.APPLICATION_JSON).content(JSON_CASSE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Une réparation après casse doit être rattachée au bon de travail concerné (RG40)"));

        mvc.perform(post("/api/interventions").contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_CASSE.replace("\"REPARATION_CASSE\"", "\"INCONNU\"")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST d'une fiche existante renvoie 409")
    void creer_doublon_renvoie409() throws Exception {
        when(service.creer(any(InterventionDTO.class)))
                .thenThrow(new IllegalStateException("Une intervention avec le numéro " + NUM_FICHE + " existe déjà"));

        mvc.perform(post("/api/interventions").contentType(MediaType.APPLICATION_JSON).content(JSON_CASSE))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("PUT renvoie l'intervention modifiée")
    void modifier_renvoie200() throws Exception {
        when(service.modifier(eq(NUM_FICHE), any(InterventionDTO.class))).thenReturn(casse());

        mvc.perform(put("/api/interventions/" + NUM_FICHE).contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_CASSE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numFicheAtelier").value(NUM_FICHE));
    }

    @Test
    @DisplayName("DELETE renvoie 204 ou 404")
    void supprimer_renvoie204ou404() throws Exception {
        mvc.perform(delete("/api/interventions/" + NUM_FICHE)).andExpect(status().isNoContent());
        verify(service).supprimer(NUM_FICHE);

        doThrow(new RessourceIntrouvableException("Aucune intervention avec le numéro A-2026-999"))
                .when(service).supprimer("A-2026-999");
        mvc.perform(delete("/api/interventions/A-2026-999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("endpoints des pièces utilisées : lister, trouver, ajouter, modifier et retirer")
    void piecesUtilisees_endpoints() throws Exception {
        Intervention intervention = casse();
        UtilisationPiece u = intervention.getUtilisationsPieces().getFirst();
        when(service.listerPieces(NUM_FICHE)).thenReturn(List.of(u));
        when(service.trouverPiece(NUM_FICHE, "84455012")).thenReturn(u);
        when(service.ajouterPiece(eq(NUM_FICHE), any(UtilisationPieceDTO.class))).thenReturn(u);
        when(service.modifierQuantitePiece(eq(NUM_FICHE), eq("84455012"), any(UtilisationPieceDTO.class))).thenReturn(u);

        mvc.perform(get("/api/interventions/" + NUM_FICHE + "/pieces"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].refFournisseur").value("84455012"))
                .andExpect(jsonPath("$[0].prixUnitaireApplique").value(186.40))
                .andExpect(jsonPath("$[0].sousTotal").value(186.40));

        mvc.perform(get("/api/interventions/" + NUM_FICHE + "/pieces/84455012"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantiteUtilisee").value(1));

        mvc.perform(post("/api/interventions/" + NUM_FICHE + "/pieces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refFournisseur\":\"84455012\",\"quantiteUtilisee\":1}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/interventions/" + NUM_FICHE + "/pieces/84455012"))
                .andExpect(jsonPath("$.sousTotal").value(186.40));

        mvc.perform(put("/api/interventions/" + NUM_FICHE + "/pieces/84455012")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantiteUtilisee\":1}"))
                .andExpect(status().isOk());

        mvc.perform(delete("/api/interventions/" + NUM_FICHE + "/pieces/84455012"))
                .andExpect(status().isNoContent());
        verify(service).retirerPiece(NUM_FICHE, "84455012");
    }
}
