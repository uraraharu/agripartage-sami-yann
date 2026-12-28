package fr.lns.agripartage.api.bontravail;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.personne.Personne;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BonTravailController.class)
@AutoConfigureMockMvc(addFilters = false)
class BonTravailControllerTest {

    private static final String JSON_CREATION = """
            {"numBon":"0412","dateBon":"2026-08-14","quantiteRealisee":18.5,
             "compteurDepart":2314.5,"compteurRetour":2323.0,
             "numInventaireMateriel":"MOI-01","idRedacteur":2,
             "matriculeChauffeur":"S02","heuresChauffeur":8.5}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BonTravailService service;

    private static BonTravail bon(int anneeTarif) {
        Exploitation gaec = new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
        Personne redacteur = new Personne("Peyrat", "Jean", gaec);
        Categorie categorie = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        categorie.ajouterTarif(anneeTarif, new BigDecimal("138.00"));
        Automoteur moissonneuse = new Automoteur("MOI-01", "Moissonneuse", categorie, redacteur,
                300, new BigDecimal("2314.5"));
        Salarie chauffeur = new Salarie("S02", "Brousse", "Thomas", Poste.CHAUFFEUR_MECANICIEN);
        chauffeur.ajouterTauxHoraire(2026, new BigDecimal("31.00"));
        BonTravail bon = new BonTravail("0412", moissonneuse, redacteur, LocalDate.of(2026, 8, 14),
                new BigDecimal("18.5"), new BigDecimal("2314.5"), new BigDecimal("2323.0"));
        bon.affecterChauffeur(chauffeur, new BigDecimal("8.5"));
        return bon;
    }

    @Test
    @DisplayName("GET liste renvoie les bons avec heures moteur et montant HT calculés")
    void lister_renvoie200() throws Exception {
        when(service.lister()).thenReturn(List.of(bon(2026)));

        mvc.perform(get("/api/bons-travail"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numBon").value("0412"))
                .andExpect(jsonPath("$[0].numInventaireMateriel").value("MOI-01"))
                .andExpect(jsonPath("$[0].matriculeChauffeur").value("S02"))
                .andExpect(jsonPath("$[0].heuresMoteur").value(8.5))
                .andExpect(jsonPath("$[0].montantHT").value(2816.50));
    }

    @Test
    @DisplayName("sans tarif pour l'année du bon, le montant HT est null au lieu d'une erreur")
    void lister_sansTarif_montantNull() throws Exception {
        when(service.listerParMateriel("MOI-01")).thenReturn(List.of(bon(2025)));

        mvc.perform(get("/api/bons-travail").param("numInventaire", "MOI-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numBon").value("0412"))
                .andExpect(jsonPath("$[0].montantHT").doesNotExist());
    }

    @Test
    @DisplayName("GET d'un numéro inconnu renvoie 404")
    void trouver_inconnu_renvoie404() throws Exception {
        when(service.trouver("9999"))
                .thenThrow(new RessourceIntrouvableException("Aucun bon de travail avec le numéro 9999"));

        mvc.perform(get("/api/bons-travail/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Aucun bon de travail avec le numéro 9999"));
    }

    @Test
    @DisplayName("POST crée le bon : 201 avec l'en-tête Location")
    void creer_renvoie201() throws Exception {
        when(service.creer(any(BonTravailDTO.class))).thenReturn(bon(2026));

        mvc.perform(post("/api/bons-travail").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/bons-travail/0412"))
                .andExpect(jsonPath("$.heuresChauffeur").value(8.5));
    }

    @Test
    @DisplayName("POST invalide renvoie 400 avec le message de l'entité")
    void creer_invalide_renvoie400() throws Exception {
        when(service.creer(any(BonTravailDTO.class)))
                .thenThrow(new IllegalArgumentException("La quantité réalisée doit être strictement positive (RG29)"));

        mvc.perform(post("/api/bons-travail").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La quantité réalisée doit être strictement positive (RG29)"));
    }

    @Test
    @DisplayName("PUT refusé par une règle d'état renvoie 409")
    void modifier_conflit_renvoie409() throws Exception {
        when(service.modifier(eq("0412"), any(BonTravailDTO.class)))
                .thenThrow(new IllegalStateException("Le matériel d'un bon de travail ne peut pas être modifié (RG28)"));

        mvc.perform(put("/api/bons-travail/0412").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("PUT valide renvoie 200 et le bon modifié")
    void modifier_renvoie200() throws Exception {
        when(service.modifier(eq("0412"), any(BonTravailDTO.class))).thenReturn(bon(2026));

        mvc.perform(put("/api/bons-travail/0412").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numBon").value("0412"));
    }

    @Test
    @DisplayName("DELETE renvoie 204")
    void supprimer_renvoie204() throws Exception {
        mvc.perform(delete("/api/bons-travail/0412"))
                .andExpect(status().isNoContent());

        verify(service).supprimer("0412");
    }
}
