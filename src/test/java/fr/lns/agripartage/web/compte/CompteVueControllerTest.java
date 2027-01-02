package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.api.compte.CompteDTO;
import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.api.personne.PersonneDTO;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.SalarieDTO;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import fr.lns.agripartage.web.exploitation.PersonneClientApi;
import fr.lns.agripartage.web.salarie.SalarieClientApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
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

@WebMvcTest(CompteVueController.class)
@AutoConfigureMockMvc(addFilters = false)
class CompteVueControllerTest {

    private static final String MOT_DE_PASSE = "tracteur-bleu-42";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CompteClientApi comptes;
    @MockitoBean
    private PersonneClientApi personnes;
    @MockitoBean
    private SalarieClientApi salaries;

    @BeforeEach
    void donnees() {
        when(comptes.lister()).thenReturn(List.of(
                new CompteDTO(1, "admin", null, null, null, Role.ADMINISTRATEUR),
                new CompteDTO(2, "jean.peyrat", null, 1, null, Role.ADHERENT, true)));
        when(personnes.lister()).thenReturn(List.of(
                new PersonneDTO(1, "Peyrat", "Jean", null, null, true, "81234567800019"),
                new PersonneDTO(3, "Mazaud", "Luc", null, null, true, "12345678900011")));
        when(salaries.lister()).thenReturn(List.of(
                new SalarieDTO("S02", "Brousse", "Thomas", Poste.CHAUFFEUR_MECANICIEN, null, true)));
    }

    private static MockHttpServletRequestBuilder creation() {
        return post("/comptes")
                .param("titulaire", "salarie:S02")
                .param("role", "MECANICIEN")
                .param("motDePasse", MOT_DE_PASSE);
    }

    @Test
    @DisplayName("GET /comptes affiche les comptes avec leur titulaire et leur rôle")
    void lister() throws Exception {
        mvc.perform(get("/comptes"))
                .andExpect(status().isOk())
                .andExpect(view().name("comptes/liste"))
                .andExpect(content().string(containsString("jean.peyrat")))
                .andExpect(content().string(containsString("Jean Peyrat (adhérent)")))
                .andExpect(content().string(containsString("administrateur")))
                .andExpect(content().string(containsString("provisoire")))
                .andExpect(content().string(containsString("href=\"/comptes/2/mot-de-passe\"")));
    }

    @Test
    @DisplayName("GET /comptes/nouveau propose les rôles et seulement les titulaires sans compte")
    void formulaire() throws Exception {
        mvc.perform(get("/comptes/nouveau"))
                .andExpect(status().isOk())
                .andExpect(view().name("comptes/formulaire"))
                .andExpect(content().string(containsString("value=\"personne:3\"")))
                .andExpect(content().string(containsString("value=\"salarie:S02\"")))
                .andExpect(content().string(not(containsString("value=\"personne:1\""))))
                .andExpect(content().string(containsString("responsable de matériel")))
                .andExpect(content().string(not(containsString("confirmationMotDePasse"))))
                .andExpect(content().string(not(containsString("name=\"identifiant\""))));
    }

    @Test
    @DisplayName("GET /comptes/nouveau range chaque rôle sous son type de titulaire, sans l'administration")
    void formulaire_rolesParTitulaire() throws Exception {
        mvc.perform(get("/comptes/nouveau"))
                .andExpect(model().attribute("rolesPersonne",
                        List.of(Role.ADHERENT, Role.RESPONSABLE_MATERIEL, Role.TRESORIERE)))
                .andExpect(model().attribute("rolesSalarie", List.of(Role.MECANICIEN)))
                .andExpect(content().string(containsString("data-titulaire=\"personne\"")))
                .andExpect(content().string(containsString("data-titulaire=\"salarie\"")))
                .andExpect(content().string(containsString("/js/compte-role.js")))
                .andExpect(content().string(not(containsString("value=\"ADMINISTRATEUR\""))));
    }

    @Test
    @DisplayName("GET /comptes/nouveau sans titulaire disponible : explication à la place du formulaire")
    void formulaire_aucunTitulaire() throws Exception {
        when(personnes.lister()).thenReturn(List.of());
        when(salaries.lister()).thenReturn(List.of());

        mvc.perform(get("/comptes/nouveau"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ont déjà un compte")))
                .andExpect(content().string(not(containsString("name=\"motDePasse\""))));
    }

    @Test
    @DisplayName("POST valide : compte créé, redirection vers la liste avec confirmation")
    void creer_succes() throws Exception {
        when(comptes.creer(any())).thenReturn(
                new CompteDTO(5, "thomas.brousse", null, null, "S02", Role.MECANICIEN));

        mvc.perform(creation())
                .andExpect(redirectedUrl("/comptes"))
                .andExpect(flash().attribute(MessagesVue.SUCCES, "Le compte a été créé. Identifiant de connexion : thomas.brousse"));

        verify(comptes).creer(new CreationCompte(MOT_DE_PASSE, null, "S02", Role.MECANICIEN));
    }

    @Test
    @DisplayName("POST refusé par l'API (409) : formulaire réaffiché avec le message et la saisie, sauf le mot de passe")
    void creer_refusApi() throws Exception {
        when(comptes.creer(any())).thenThrow(new ErreurApiException(409, "Ce salarié a déjà un compte"));

        mvc.perform(creation())
                .andExpect(status().isOk())
                .andExpect(view().name("comptes/formulaire"))
                .andExpect(model().attribute(MessagesVue.ERREUR, "Ce salarié a déjà un compte"))
                .andExpect(content().string(containsString("value=\"salarie:S02\" selected=\"selected\"")))
                .andExpect(content().string(not(containsString(MOT_DE_PASSE))));
    }

    @Test
    @DisplayName("POST avec une panne de l'API (500) : page d'erreur 502")
    void creer_panneApi() throws Exception {
        when(comptes.creer(any())).thenThrow(new ErreurApiException(500, "Erreur du service"));

        mvc.perform(creation())
                .andExpect(status().isBadGateway())
                .andExpect(view().name("erreur"));
    }

    @Test
    @DisplayName("GET /comptes : pas de réinitialisation proposée pour son propre compte")
    void lister_sansReinitialisationDeSoi() throws Exception {
        mvc.perform(get("/comptes").principal(new TestingAuthenticationToken("admin", null)))
                .andExpect(content().string(not(containsString("href=\"/comptes/1/mot-de-passe\""))))
                .andExpect(content().string(containsString("href=\"/comptes/2/mot-de-passe\"")));
    }

    @Test
    @DisplayName("GET /comptes/{id}/mot-de-passe affiche le compte concerné")
    void reinitialisation_formulaire() throws Exception {
        when(comptes.trouver(2)).thenReturn(new CompteDTO(2, "jean.peyrat", null, 1, null, Role.ADHERENT));

        mvc.perform(get("/comptes/2/mot-de-passe"))
                .andExpect(status().isOk())
                .andExpect(view().name("comptes/mot-de-passe"))
                .andExpect(content().string(containsString("jean.peyrat")))
                .andExpect(content().string(containsString("Jean Peyrat (adhérent)")));
    }

    @Test
    @DisplayName("POST /comptes/{id}/mot-de-passe : réinitialisation puis retour à la liste")
    void reinitialisation_succes() throws Exception {
        when(comptes.trouver(2)).thenReturn(new CompteDTO(2, "jean.peyrat", null, 1, null, Role.ADHERENT));

        mvc.perform(post("/comptes/2/mot-de-passe").param("motDePasse", MOT_DE_PASSE))
                .andExpect(redirectedUrl("/comptes"))
                .andExpect(flash().attribute(MessagesVue.SUCCES,
                        "Le mot de passe de jean.peyrat a été réinitialisé. Transmettez-lui le mot de passe provisoire."));

        verify(comptes).reinitialiserMotDePasse(2, MOT_DE_PASSE);
    }

    @Test
    @DisplayName("POST /comptes/{id}/mot-de-passe refusé : formulaire réaffiché sans le mot de passe")
    void reinitialisation_refus() throws Exception {
        when(comptes.trouver(2)).thenReturn(new CompteDTO(2, "jean.peyrat", null, 1, null, Role.ADHERENT));
        doThrow(new ErreurApiException(400, "Le mot de passe doit compter au moins 12 caractères"))
                .when(comptes).reinitialiserMotDePasse(2, "court");

        mvc.perform(post("/comptes/2/mot-de-passe").param("motDePasse", "court"))
                .andExpect(status().isOk())
                .andExpect(view().name("comptes/mot-de-passe"))
                .andExpect(model().attribute(MessagesVue.ERREUR, "Le mot de passe doit compter au moins 12 caractères"))
                .andExpect(content().string(not(containsString("value=\"court\""))));
    }
}
