package fr.lns.agripartage.api.reservation;

import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.materiel.Materiel;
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
import java.time.LocalDateTime;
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

@WebMvcTest(ReservationController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReservationControllerTest {

    private static final String NUM_RESERVATION = "R-0387";
    private static final String JSON_CREATION = """
            {"numReservation":"R-0387","debut":"2026-08-13T07:00:00","fin":"2026-08-14T20:00:00",
             "numInventaireMateriel":"MOI-01","idDemandeur":2}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReservationService service;

    private static Reservation reservation() {
        Exploitation gaec = new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
        Personne resp = new Personne("Faure", "Paul", gaec);
        Personne demandeur = new Personne("Peyrat", "Jean", gaec);
        Materiel materiel = new Automoteur("MOI-01", "Moissonneuse",
                new Categorie("Moissonneuse", UniteFacturation.HECTARE),
                resp, 300, new BigDecimal("2314.5"));
        return new Reservation(NUM_RESERVATION, materiel, demandeur,
                LocalDateTime.of(2026, 8, 10, 9, 0),
                LocalDateTime.of(2026, 8, 13, 7, 0),
                LocalDateTime.of(2026, 8, 14, 20, 0));
    }

    @Test
    @DisplayName("GET liste renvoie les réservations avec leur durée calculée")
    void lister_renvoie200() throws Exception {
        when(service.lister()).thenReturn(List.of(reservation()));

        mvc.perform(get("/api/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numReservation").value(NUM_RESERVATION))
                .andExpect(jsonPath("$[0].statut").value("DEMANDEE"))
                .andExpect(jsonPath("$[0].dureeHeures").value(37.00));
    }

    @Test
    @DisplayName("GET avec paramètre numInventaire filtre par matériel")
    void lister_parMateriel_renvoie200() throws Exception {
        when(service.listerParMateriel("MOI-01")).thenReturn(List.of(reservation()));

        mvc.perform(get("/api/reservations").param("numInventaire", "MOI-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numInventaireMateriel").value("MOI-01"));
    }

    @Test
    @DisplayName("GET d'un numéro inconnu renvoie 404")
    void trouver_inconnu_renvoie404() throws Exception {
        when(service.trouver("R-9999"))
                .thenThrow(new RessourceIntrouvableException("Aucune réservation avec le numéro R-9999"));

        mvc.perform(get("/api/reservations/R-9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Aucune réservation avec le numéro R-9999"));
    }

    @Test
    @DisplayName("POST valide renvoie 201 et l'emplacement")
    void creer_valide_renvoie201() throws Exception {
        when(service.creer(any(ReservationDTO.class))).thenReturn(reservation());

        mvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/reservations/R-0387"))
                .andExpect(jsonPath("$.statut").value("DEMANDEE"));
    }

    @Test
    @DisplayName("POST avec fin antérieure au début renvoie 400")
    void creer_invalide_renvoie400() throws Exception {
        when(service.creer(any(ReservationDTO.class)))
                .thenThrow(new IllegalArgumentException("La date de fin doit être postérieure à la date de début"));

        mvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La date de fin doit être postérieure à la date de début"));
    }

    @Test
    @DisplayName("PUT confirmer par un non-responsable ou avec chevauchement renvoie 409")
    void confirmer_refuse_renvoie409() throws Exception {
        when(service.confirmer(NUM_RESERVATION, 2))
                .thenThrow(new IllegalStateException(
                        "Seul le responsable du matériel MOI-01 peut confirmer cette réservation (RG24)"));

        mvc.perform(put("/api/reservations/R-0387/confirmer").param("idConfirmateur", "2"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "Seul le responsable du matériel MOI-01 peut confirmer cette réservation (RG24)"));
    }

    @Test
    @DisplayName("PUT annuler renvoie 200 avec statut ANNULEE")
    void annuler_renvoie200() throws Exception {
        Reservation annulee = reservation();
        annulee.annuler();
        when(service.annuler(NUM_RESERVATION)).thenReturn(annulee);

        mvc.perform(put("/api/reservations/R-0387/annuler"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULEE"));
    }

    @Test
    @DisplayName("PUT modifier renvoie 200")
    void modifier_renvoie200() throws Exception {
        when(service.modifier(eq(NUM_RESERVATION), any(ReservationDTO.class))).thenReturn(reservation());

        mvc.perform(put("/api/reservations/R-0387").contentType(MediaType.APPLICATION_JSON).content(JSON_CREATION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numReservation").value(NUM_RESERVATION));
    }

    @Test
    @DisplayName("DELETE renvoie 204")
    void supprimer_renvoie204() throws Exception {
        mvc.perform(delete("/api/reservations/R-0387")).andExpect(status().isNoContent());

        verify(service).supprimer(NUM_RESERVATION);
    }
}
