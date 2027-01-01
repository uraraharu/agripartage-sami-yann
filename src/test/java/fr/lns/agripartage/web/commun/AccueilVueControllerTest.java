package fr.lns.agripartage.web.commun;

import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.api.facture.FactureDTO;
import fr.lns.agripartage.api.facture.StatutFacture;
import fr.lns.agripartage.api.materiel.EtatMateriel;
import fr.lns.agripartage.api.materiel.MaterielDTO;
import fr.lns.agripartage.api.materiel.TypeMateriel;
import fr.lns.agripartage.api.reservation.EtatReservation;
import fr.lns.agripartage.api.reservation.ReservationDTO;
import fr.lns.agripartage.web.facture.FactureClientApi;
import fr.lns.agripartage.web.materiel.MaterielClientApi;
import fr.lns.agripartage.web.reservation.ReservationClientApi;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(AccueilVueController.class)
@AutoConfigureMockMvc(addFilters = false)
class AccueilVueControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReservationClientApi reservationClient;

    @MockitoBean
    private MaterielClientApi materielClient;

    @MockitoBean
    private FactureClientApi factureClient;

    @AfterEach
    void nettoyerContexte() {
        SecurityContextHolder.clearContext();
    }

    private static Authentication connecterComme(String identifiant, Role role) {
        UtilisateurConnecte utilisateur = new UtilisateurConnecte(identifiant, null, null, role, "jeton");
        Authentication auth = UsernamePasswordAuthenticationToken.authenticated(
                utilisateur, null, List.of(new SimpleGrantedAuthority(role.autorite())));
        SecurityContextHolder.getContext().setAuthentication(auth);
        return auth;
    }

    @Test
    @DisplayName("GET / affiche le tableau de bord dans la mise en page commune (vides par défaut)")
    void accueil_miseEnPageCommune() throws Exception {
        Authentication admin = connecterComme("admin", Role.ADMINISTRATEUR);
        when(reservationClient.lister()).thenReturn(List.of());
        when(materielClient.lister(EtatMateriel.EN_PANNE)).thenReturn(List.of());
        when(factureClient.listerEnRetard()).thenReturn(List.of());

        mvc.perform(get("/").principal(admin))
                .andExpect(status().isOk())
                .andExpect(view().name("accueil"))
                .andExpect(content().string(containsString("<title>Accueil – AgriPartage</title>")))
                .andExpect(content().string(containsString("/css/agripartage.css")))
                .andExpect(content().string(containsString("href=\"/materiels\"")))
                .andExpect(content().string(containsString("href=\"/factures\"")))
                .andExpect(content().string(containsString("gestion du matériel partagé de la CUMA")))
                .andExpect(content().string(containsString("Aucune réservation prévue aujourd'hui.")))
                .andExpect(content().string(containsString("Aucun matériel en panne signalé.")))
                .andExpect(content().string(containsString("Aucune facture en retard de paiement.")))
                .andExpect(content().string(not(containsString("message-erreur"))));
    }

    @Test
    @DisplayName("GET / en mécanicien masque les réservations, les factures et leurs menus")
    void accueil_mecanicien_masqueReservationsEtFactures() throws Exception {
        Authentication mecanicien = connecterComme("paul", Role.MECANICIEN);
        when(materielClient.lister(EtatMateriel.EN_PANNE)).thenReturn(List.of());

        mvc.perform(get("/").principal(mecanicien))
                .andExpect(status().isOk())
                .andExpect(view().name("accueil"))
                .andExpect(content().string(containsString("Matériels en panne")))
                .andExpect(content().string(not(containsString("Factures en retard"))))
                .andExpect(content().string(not(containsString("href=\"/factures\""))));

        verifyNoInteractions(reservationClient, factureClient);
    }

    @Test
    @DisplayName("GET / filtre les réservations actives du jour et affiche pannes et retards")
    void accueil_afficheDonneesDuTableauDeBord() throws Exception {
        Authentication admin = connecterComme("admin", Role.ADMINISTRATEUR);
        LocalDate aujourdhui = LocalDate.now();
        ReservationDTO duJour = new ReservationDTO(
                "R-0101", aujourdhui.minusDays(2).atTime(9, 0),
                aujourdhui.atTime(8, 0), aujourdhui.atTime(18, 0),
                EtatReservation.CONFIRMEE, "TRA-01", 1, new BigDecimal("10.00"));
        ReservationDTO multiJours = new ReservationDTO(
                "R-0102", aujourdhui.minusDays(3).atTime(9, 0),
                aujourdhui.minusDays(1).atTime(7, 0), aujourdhui.plusDays(1).atTime(19, 0),
                EtatReservation.DEMANDEE, "CHA-01", 2, new BigDecimal("36.00"));
        ReservationDTO annulee = new ReservationDTO(
                "R-0103", aujourdhui.minusDays(1).atTime(9, 0),
                aujourdhui.atTime(9, 0), aujourdhui.atTime(12, 0),
                EtatReservation.ANNULEE, "BRO-01", 1, new BigDecimal("3.00"));
        ReservationDTO demain = new ReservationDTO(
                "R-0104", aujourdhui.atTime(9, 0),
                aujourdhui.plusDays(1).atTime(8, 0), aujourdhui.plusDays(1).atTime(12, 0),
                EtatReservation.CONFIRMEE, "MOI-01", 1, new BigDecimal("4.00"));

        MaterielDTO enPanne = new MaterielDTO(
                "MOI-01", TypeMateriel.AUTOMOTEUR, "Moissonneuse", "New Holland", "CX5.80",
                LocalDate.of(2021, 6, 15), new BigDecimal("245000.00"), EtatMateriel.EN_PANNE,
                1, 1, 300, new BigDecimal("2323.0"), "AA-123-BB", null, null);

        FactureDTO enRetard = new FactureDTO(
                "2026-0214", LocalDate.of(2026, 9, 5), YearMonth.of(2026, 8), "81234567800019",
                List.of("0412"), new BigDecimal("20.00"), LocalDate.of(2026, 10, 5),
                StatutFacture.EN_RETARD, null,
                new BigDecimal("2954.50"), new BigDecimal("150.00"), new BigDecimal("3104.50"),
                new BigDecimal("620.90"), new BigDecimal("3725.40"));

        when(reservationClient.lister()).thenReturn(List.of(duJour, multiJours, annulee, demain));
        when(materielClient.lister(EtatMateriel.EN_PANNE)).thenReturn(List.of(enPanne));
        when(factureClient.listerEnRetard()).thenReturn(List.of(enRetard));

        mvc.perform(get("/").principal(admin))
                .andExpect(status().isOk())
                .andExpect(view().name("accueil"))
                .andExpect(model().attribute("reservationsDuJour", hasSize(2)))
                .andExpect(model().attribute("materielsEnPanne", hasSize(1)))
                .andExpect(model().attribute("facturesEnRetard", hasSize(1)))
                .andExpect(content().string(containsString("R-0101")))
                .andExpect(content().string(containsString("R-0102")))
                .andExpect(content().string(not(containsString("R-0103"))))
                .andExpect(content().string(not(containsString("R-0104"))))
                .andExpect(content().string(containsString("MOI-01")))
                .andExpect(content().string(containsString("Moissonneuse")))
                .andExpect(content().string(containsString("2026-0214")))
                .andExpect(content().string(containsString("81234567800019")));
    }

    @Test
    @DisplayName("GET / délègue les erreurs API au gestionnaire d'erreurs commun")
    void accueil_erreurApi_affichePageErreur() throws Exception {
        Authentication admin = connecterComme("admin", Role.ADMINISTRATEUR);
        when(reservationClient.lister()).thenThrow(new ErreurApiException(503, "Service indisponible"));

        mvc.perform(get("/").principal(admin))
                .andExpect(status().isBadGateway())
                .andExpect(view().name("erreur"))
                .andExpect(content().string(containsString("Service indisponible")));
    }

    @Test
    @DisplayName("Un message de succès en attribut flash est affiché par le fragment messages")
    void accueil_messageSucces_affiche() throws Exception {
        Authentication admin = connecterComme("admin", Role.ADMINISTRATEUR);
        when(reservationClient.lister()).thenReturn(List.of());
        when(materielClient.lister(EtatMateriel.EN_PANNE)).thenReturn(List.of());
        when(factureClient.listerEnRetard()).thenReturn(List.of());

        mvc.perform(get("/").principal(admin).flashAttr(MessagesVue.SUCCES, "Réservation enregistrée"))
                .andExpect(status().isOk())
                .andExpect(flash().attributeCount(0))
                .andExpect(content().string(containsString("role=\"status\"")))
                .andExpect(content().string(containsString("Réservation enregistrée")));
    }

    @Test
    @DisplayName("La feuille de style commune est servie")
    void feuilleDeStyle_servie() throws Exception {
        mvc.perform(get("/css/agripartage.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(".message-erreur")));
    }
}
