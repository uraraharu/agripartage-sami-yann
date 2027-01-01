package fr.lns.agripartage.web.reservation;

import fr.lns.agripartage.api.reservation.EtatReservation;
import fr.lns.agripartage.api.reservation.ReservationDTO;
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
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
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

@WebMvcTest(ReservationVueController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReservationVueControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReservationClientApi clientApi;

    private static ReservationDTO reservation(String num, EtatReservation statut,
                                              LocalDateTime debut, LocalDateTime fin) {
        return new ReservationDTO(num, LocalDateTime.of(2026, 8, 1, 9, 0),
                debut, fin, statut, "MOI-01", 2, new BigDecimal("37.00"));
    }

    private static ReservationDTO r0387(EtatReservation statut) {
        return reservation("R-0387", statut,
                LocalDateTime.of(2026, 8, 13, 7, 0), LocalDateTime.of(2026, 8, 14, 20, 0));
    }

    @Test
    @DisplayName("GET /reservations affiche le planning et signale les conflits qui se chevauchent")
    void lister_affichePlanningEtConflits() throws Exception {
        ReservationDTO r1 = r0387(EtatReservation.CONFIRMEE);
        ReservationDTO r2 = reservation("R-0388", EtatReservation.DEMANDEE,
                LocalDateTime.of(2026, 8, 14, 14, 0), LocalDateTime.of(2026, 8, 15, 18, 0));
        when(clientApi.lister()).thenReturn(List.of(r1, r2));

        mvc.perform(get("/reservations"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservations/liste"))
                .andExpect(model().attribute("reservations", hasSize(2)))
                .andExpect(content().string(containsString("R-0387")))
                .andExpect(content().string(containsString("R-0388")))
                .andExpect(content().string(containsString("Conflit de créneau")));

        when(clientApi.listerParMateriel("MOI-01")).thenReturn(List.of(r1));
        mvc.perform(get("/reservations").param("numInventaire", " MOI-01 "))
                .andExpect(status().isOk())
                .andExpect(model().attribute("numInventaire", "MOI-01"))
                .andExpect(model().attribute("reservations", hasSize(1)));
        verify(clientApi).listerParMateriel("MOI-01");
    }

    @Test
    @DisplayName("GET /reservations/nouvelle affiche le formulaire pré-rempli si un matériel est filtré")
    void formulaireCreation_afficheFormulaire() throws Exception {
        mvc.perform(get("/reservations/nouvelle").param("numInventaire", "MOI-01"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservations/formulaire"))
                .andExpect(model().attribute("creation", true))
                .andExpect(content().string(containsString("MOI-01")));
    }

    @Test
    @DisplayName("POST /reservations valide redirige vers la fiche avec message de succès")
    void creer_valide_redirige() throws Exception {
        when(clientApi.creer(any(ReservationDTO.class))).thenReturn(r0387(EtatReservation.DEMANDEE));

        mvc.perform(post("/reservations")
                        .param("numReservation", "R-0387")
                        .param("numInventaireMateriel", "MOI-01")
                        .param("idDemandeur", "2")
                        .param("debut", "2026-08-13T07:00")
                        .param("fin", "2026-08-14T20:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservations/R-0387"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "La réservation R-0387 a été enregistrée."));
    }

    @Test
    @DisplayName("POST /reservations en erreur 400 réaffiche le formulaire avec le message et les valeurs saisies")
    void creer_erreurApi_reafficheFormulaire() throws Exception {
        when(clientApi.creer(any(ReservationDTO.class)))
                .thenThrow(new ErreurApiException(400, "La date de fin doit être postérieure à la date de début"));

        mvc.perform(post("/reservations")
                        .param("numReservation", "R-0389")
                        .param("numInventaireMateriel", "MOI-01")
                        .param("idDemandeur", "2")
                        .param("debut", "2026-08-20T10:00")
                        .param("fin", "2026-08-20T09:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservations/formulaire"))
                .andExpect(model().attribute("creation", true))
                .andExpect(model().attribute(MessagesVue.ERREUR,
                        "La date de fin doit être postérieure à la date de début"))
                .andExpect(content().string(containsString("R-0389")))
                .andExpect(content().string(containsString("2026-08-20T10:00")));
    }

    @Test
    @DisplayName("GET /reservations/{num} affiche la fiche et les conflits éventuels, ou 404 si inconnue")
    void detail_afficheOu404() throws Exception {
        ReservationDTO r1 = r0387(EtatReservation.DEMANDEE);
        ReservationDTO r2 = reservation("R-0388", EtatReservation.CONFIRMEE,
                LocalDateTime.of(2026, 8, 14, 14, 0), LocalDateTime.of(2026, 8, 15, 18, 0));
        when(clientApi.trouver("R-0387")).thenReturn(r1);
        when(clientApi.listerParMateriel("MOI-01")).thenReturn(List.of(r1, r2));

        mvc.perform(get("/reservations/R-0387"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservations/detail"))
                .andExpect(model().attribute("conflits", hasSize(1)))
                .andExpect(content().string(containsString("Confirmer la réservation")))
                .andExpect(content().string(containsString("R-0388")));

        when(clientApi.trouver("R-9999"))
                .thenThrow(new ErreurApiException(404, "Aucune réservation avec le numéro R-9999"));
        mvc.perform(get("/reservations/R-9999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("erreur"))
                .andExpect(content().string(containsString("Aucune réservation avec le numéro R-9999")));
    }

    @Test
    @DisplayName("GET et POST /reservations/{num}/modifier gèrent succès et erreurs de l'API")
    void modification_succesEtErreur() throws Exception {
        when(clientApi.trouver("R-0387")).thenReturn(r0387(EtatReservation.DEMANDEE));
        mvc.perform(get("/reservations/R-0387/modifier"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservations/formulaire"))
                .andExpect(model().attribute("creation", false));

        when(clientApi.modifier(eq("R-0387"), any(ReservationDTO.class)))
                .thenReturn(r0387(EtatReservation.DEMANDEE));
        mvc.perform(post("/reservations/R-0387")
                        .param("debut", "2026-08-13T08:00")
                        .param("fin", "2026-08-14T19:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservations/R-0387"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "La réservation R-0387 a été modifiée."));

        when(clientApi.modifier(eq("R-0387"), any(ReservationDTO.class)))
                .thenThrow(new ErreurApiException(409, "Seule une réservation demandée peut voir sa période modifiée"));
        mvc.perform(post("/reservations/R-0387")
                        .param("debut", "2026-08-13T08:00")
                        .param("fin", "2026-08-14T19:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("reservations/formulaire"))
                .andExpect(model().attribute(MessagesVue.ERREUR,
                        "Seule une réservation demandée peut voir sa période modifiée"));
    }

    @Test
    @DisplayName("POST /reservations/{num}/confirmer gère confirmation, id manquant et refus 409 (RG24, RG25)")
    void confirmer_succesEtRefus() throws Exception {
        mvc.perform(post("/reservations/R-0387/confirmer"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservations/R-0387"))
                .andExpect(flash().attribute(MessagesVue.ERREUR,
                        "L'identifiant du responsable confirmateur est obligatoire."));
        verify(clientApi, never()).confirmer(any(), any());

        when(clientApi.confirmer("R-0387", 1)).thenReturn(r0387(EtatReservation.CONFIRMEE));
        mvc.perform(post("/reservations/R-0387/confirmer").param("idConfirmateur", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservations/R-0387"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "La réservation R-0387 est confirmée."));

        when(clientApi.confirmer("R-0387", 2))
                .thenThrow(new ErreurApiException(409,
                        "Seul le responsable du matériel MOI-01 peut confirmer cette réservation (RG24)"));
        mvc.perform(post("/reservations/R-0387/confirmer").param("idConfirmateur", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservations/R-0387"))
                .andExpect(flash().attribute(MessagesVue.ERREUR,
                        "Seul le responsable du matériel MOI-01 peut confirmer cette réservation (RG24)"));
    }

    @Test
    @DisplayName("POST annuler et supprimer redirigent avec succès ou message d'erreur")
    void annuler_et_supprimer() throws Exception {
        when(clientApi.annuler("R-0387")).thenReturn(r0387(EtatReservation.ANNULEE));
        mvc.perform(post("/reservations/R-0387/annuler"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservations/R-0387"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "La réservation R-0387 a été annulée."));

        when(clientApi.annuler("R-0387"))
                .thenThrow(new ErreurApiException(409, "La réservation R-0387 est déjà annulée"));
        mvc.perform(post("/reservations/R-0387/annuler"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservations/R-0387"))
                .andExpect(flash().attribute(MessagesVue.ERREUR, "La réservation R-0387 est déjà annulée"));

        mvc.perform(post("/reservations/R-0387/supprimer"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservations"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "La réservation R-0387 a été supprimée."));

        doThrow(new ErreurApiException(409, "Suppression impossible"))
                .when(clientApi).supprimer("R-0387");
        mvc.perform(post("/reservations/R-0387/supprimer"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservations/R-0387"))
                .andExpect(flash().attribute(MessagesVue.ERREUR, "Suppression impossible"));
    }
}
