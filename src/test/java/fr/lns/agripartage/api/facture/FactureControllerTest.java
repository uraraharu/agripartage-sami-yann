package fr.lns.agripartage.api.facture;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.materiel.OutilAttele;
import fr.lns.agripartage.api.personne.Personne;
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
import java.time.YearMonth;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FactureController.class)
@AutoConfigureMockMvc(addFilters = false)
class FactureControllerTest {

    private static final String JSON_CREATION = """
            {"numFacture":"2026-0214","siretExploitation":"81234567800019","moisFacture":"2026-08",
             "dateEmission":"2026-09-05","numBons":["0398"]}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private FactureService service;

    /** Facture d'août 2026 avec un bon de 3 h de broyeur à 46,00 € (138,00 € HT). */
    private static Facture facture() {
        Exploitation gaec = new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
        Personne jean = new Personne("Peyrat", "Jean", gaec);
        Categorie categorie = new Categorie("Broyeur", UniteFacturation.HEURE);
        categorie.ajouterTarif(2026, new BigDecimal("46.00"));
        OutilAttele broyeur = new OutilAttele("BRO-01", "Broyeur", categorie, jean, new BigDecimal("2.50"), 90);
        Facture facture = new Facture("2026-0214", gaec, YearMonth.of(2026, 8), LocalDate.of(2026, 9, 5));
        facture.ajouterBon(new BonTravail("0398", broyeur, jean, LocalDate.of(2026, 8, 3),
                new BigDecimal("3"), null, null));
        return facture;
    }

    @Test
    @DisplayName("GET liste renvoie les factures avec leurs totaux et leur statut")
    void lister_renvoie200() throws Exception {
        Facture payee = facture();
        payee.enregistrerPaiement(LocalDate.of(2026, 9, 28));
        when(service.lister()).thenReturn(List.of(payee));

        mvc.perform(get("/api/factures"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numFacture").value("2026-0214"))
                .andExpect(jsonPath("$[0].moisFacture").value("2026-08"))
                .andExpect(jsonPath("$[0].siretExploitation").value("81234567800019"))
                .andExpect(jsonPath("$[0].numBons[0]").value("0398"))
                .andExpect(jsonPath("$[0].dateEcheance").value("2026-10-05"))
                .andExpect(jsonPath("$[0].statut").value("PAYEE"))
                .andExpect(jsonPath("$[0].totalHT").value(138.00))
                .andExpect(jsonPath("$[0].montantTva").value(27.60))
                .andExpect(jsonPath("$[0].totalTTC").value(165.60));
    }

    @Test
    @DisplayName("GET avec ?siret filtre par exploitation ; une facture non payée échue est en retard")
    void lister_parExploitation_statutEnRetard() throws Exception {
        when(service.listerParExploitation("81234567800019")).thenReturn(List.of(facture()));

        mvc.perform(get("/api/factures").param("siret", "81234567800019"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].statut").value("EN_RETARD"));
    }

    @Test
    @DisplayName("GET d'un numéro inconnu renvoie 404")
    void trouver_inconnu_renvoie404() throws Exception {
        when(service.trouver("2026-9999"))
                .thenThrow(new RessourceIntrouvableException("Aucune facture avec le numéro 2026-9999"));

        mvc.perform(get("/api/factures/2026-9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Aucune facture avec le numéro 2026-9999"));
    }

    @Test
    @DisplayName("POST crée la facture : 201 avec l'en-tête Location")
    void creer_renvoie201() throws Exception {
        when(service.creer(any(FactureDTO.class))).thenReturn(facture());

        mvc.perform(post("/api/factures").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/factures/2026-0214"))
                .andExpect(jsonPath("$.tauxTva").value(20.00));
    }

    @Test
    @DisplayName("POST d'un bon déjà facturé renvoie 409")
    void creer_bonDejaFacture_renvoie409() throws Exception {
        when(service.creer(any(FactureDTO.class))).thenThrow(new IllegalStateException(
                "Le bon 0398 est déjà facturé (facture 2026-0200) : un bon n'est facturé qu'une seule fois (RG46)"));

        mvc.perform(post("/api/factures").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "Le bon 0398 est déjà facturé (facture 2026-0200) : un bon n'est facturé qu'une seule fois (RG46)"));
    }

    @Test
    @DisplayName("POST avec un numéro invalide renvoie 400")
    void creer_invalide_renvoie400() throws Exception {
        when(service.creer(any(FactureDTO.class))).thenThrow(new IllegalArgumentException(
                "Le numéro de facture doit respecter le format AAAA-NNNN (ex. 2026-0214) : 26-14"));

        mvc.perform(post("/api/factures").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /generation génère la facture du mois : 201 avec l'en-tête Location")
    void generer_renvoie201() throws Exception {
        when(service.genererFactureMensuelle("81234567800019", YearMonth.of(2026, 8), LocalDate.of(2026, 9, 5)))
                .thenReturn(facture());

        mvc.perform(post("/api/factures/generation")
                        .param("siret", "81234567800019")
                        .param("mois", "2026-08")
                        .param("dateEmission", "2026-09-05"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/factures/2026-0214"))
                .andExpect(jsonPath("$.moisFacture").value("2026-08"))
                .andExpect(jsonPath("$.totalHT").value(138.00));
    }

    @Test
    @DisplayName("POST /generation sans date d'émission laisse le service prendre la date du jour")
    void generer_sansDateEmission_transmetNull() throws Exception {
        when(service.genererFactureMensuelle("81234567800019", YearMonth.of(2026, 8), null)).thenReturn(facture());

        mvc.perform(post("/api/factures/generation").param("siret", "81234567800019").param("mois", "2026-08"))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("POST /generation sans mois ou avec un mois illisible renvoie 400")
    void generer_moisAbsentOuIllisible_renvoie400() throws Exception {
        mvc.perform(post("/api/factures/generation").param("siret", "81234567800019"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/factures/generation").param("siret", "81234567800019").param("mois", "août"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /generation d'un mois déjà facturé renvoie 409")
    void generer_moisDejaFacture_renvoie409() throws Exception {
        when(service.genererFactureMensuelle("81234567800019", YearMonth.of(2026, 8), null)).thenThrow(
                new IllegalStateException("L'exploitation 81234567800019 a déjà une facture pour le mois 2026-08 (RG45)"));

        mvc.perform(post("/api/factures/generation").param("siret", "81234567800019").param("mois", "2026-08"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("L'exploitation 81234567800019 a déjà une facture pour le mois 2026-08 (RG45)"));
    }

    @Test
    @DisplayName("PUT /paiement enregistre le paiement et renvoie la facture payée")
    void enregistrerPaiement_renvoie200() throws Exception {
        Facture payee = facture();
        payee.enregistrerPaiement(LocalDate.of(2026, 9, 28));
        when(service.enregistrerPaiement("2026-0214", LocalDate.of(2026, 9, 28))).thenReturn(payee);

        mvc.perform(put("/api/factures/2026-0214/paiement").param("datePaiement", "2026-09-28"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("PAYEE"))
                .andExpect(jsonPath("$.datePaiement").value("2026-09-28"));
    }

    @Test
    @DisplayName("PUT /paiement sans date renvoie 400")
    void enregistrerPaiement_sansDate_renvoie400() throws Exception {
        mvc.perform(put("/api/factures/2026-0214/paiement"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("DELETE renvoie 204")
    void supprimer_renvoie204() throws Exception {
        mvc.perform(delete("/api/factures/2026-0214"))
                .andExpect(status().isNoContent());

        verify(service).supprimer("2026-0214");
    }
}
