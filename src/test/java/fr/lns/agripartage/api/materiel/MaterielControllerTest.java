package fr.lns.agripartage.api.materiel;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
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

@WebMvcTest(MaterielController.class)
@AutoConfigureMockMvc(addFilters = false)
class MaterielControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MaterielService service;

    private static Automoteur moissonneuse() {
        Exploitation gaec = new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2010, 1, 15), 10);
        Personne peyrat = new Personne("Peyrat", "Jean", gaec);
        Categorie categorie = new Categorie("Moissonneuse-batteuse", UniteFacturation.HECTARE);
        Automoteur moissonneuse = new Automoteur("MOI-01", "Moissonneuse", categorie, peyrat, 300,
                new BigDecimal("2323.0"));
        moissonneuse.setImmatriculation("AB-123-CD");
        return moissonneuse;
    }

    @Test
    @DisplayName("GET liste renvoie les matériels avec leur type et leurs champs propres ; filtre par état")
    void lister_renvoie200() throws Exception {
        when(service.lister(null)).thenReturn(List.of(moissonneuse()));
        when(service.lister(EtatMateriel.EN_PANNE)).thenReturn(List.of());

        mvc.perform(get("/api/materiels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numInventaire").value("MOI-01"))
                .andExpect(jsonPath("$[0].type").value("AUTOMOTEUR"))
                .andExpect(jsonPath("$[0].etat").value("DISPONIBLE"))
                .andExpect(jsonPath("$[0].compteurHoraire").value(2323.0))
                .andExpect(jsonPath("$[0].largeurTravailM").doesNotExist());
        mvc.perform(get("/api/materiels").param("etat", "EN_PANNE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        verify(service).lister(EtatMateriel.EN_PANNE);
    }

    @Test
    @DisplayName("GET d'un numéro inconnu renvoie 404")
    void trouver_inconnu_renvoie404() throws Exception {
        when(service.trouver("XXX-99"))
                .thenThrow(new RessourceIntrouvableException("Aucun matériel avec le numéro d'inventaire XXX-99"));

        mvc.perform(get("/api/materiels/XXX-99")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST valide renvoie 201 et l'adresse du matériel ; un numéro déjà utilisé renvoie 409")
    void creer_creeOuConflit() throws Exception {
        when(service.creer(any(MaterielDTO.class))).thenReturn(moissonneuse());
        String json = "{\"numInventaire\":\"MOI-01\",\"type\":\"AUTOMOTEUR\",\"designation\":\"Moissonneuse\","
                + "\"idCategorie\":1,\"idResponsable\":1,\"puissanceCh\":300,\"compteurHoraire\":2323.0}";

        mvc.perform(post("/api/materiels").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/materiels/MOI-01"));

        when(service.creer(any(MaterielDTO.class)))
                .thenThrow(new IllegalStateException("Un matériel avec le numéro d'inventaire MOI-01 existe déjà (RG7)"));
        mvc.perform(post("/api/materiels").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Un matériel avec le numéro d'inventaire MOI-01 existe déjà (RG7)"));
    }

    @Test
    @DisplayName("PUT modifie le matériel ; un compteur en baisse renvoie 400 (RG15)")
    void modifier_succesEtRefus() throws Exception {
        when(service.modifier(eq("MOI-01"), any(MaterielDTO.class))).thenReturn(moissonneuse());
        mvc.perform(put("/api/materiels/MOI-01").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"designation\":\"Moissonneuse\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.immatriculation").value("AB-123-CD"));

        when(service.modifier(eq("MOI-01"), any(MaterielDTO.class)))
                .thenThrow(new IllegalArgumentException("Le compteur horaire ne peut qu'augmenter (RG15)"));
        mvc.perform(put("/api/materiels/MOI-01").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"compteurHoraire\":1.0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT de l'état renvoie le matériel ; un matériel réformé renvoie 409 (RG13)")
    void changerEtat_succesEtRefus() throws Exception {
        Automoteur enPanne = moissonneuse();
        enPanne.setEtat(EtatMateriel.EN_PANNE);
        when(service.changerEtat("MOI-01", EtatMateriel.EN_PANNE)).thenReturn(enPanne);
        when(service.changerEtat("MOI-02", EtatMateriel.DISPONIBLE))
                .thenThrow(new IllegalStateException("Le matériel MOI-02 est réformé : son état ne peut plus changer (RG13)"));

        mvc.perform(put("/api/materiels/MOI-01/etat").param("etat", "EN_PANNE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("EN_PANNE"));
        mvc.perform(put("/api/materiels/MOI-02/etat").param("etat", "DISPONIBLE"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("DELETE renvoie 204 ; GET du coût d'entretien renvoie le montant de l'année")
    void supprimer_et_coutEntretien() throws Exception {
        when(service.coutEntretien("MOI-01", 2026)).thenReturn(new BigDecimal("420.50"));

        mvc.perform(delete("/api/materiels/MOI-01")).andExpect(status().isNoContent());
        verify(service).supprimer("MOI-01");
        mvc.perform(get("/api/materiels/MOI-01/cout-entretien").param("annee", "2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.annee").value(2026))
                .andExpect(jsonPath("$.montant").value(420.50));
    }
}
