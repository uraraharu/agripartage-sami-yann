package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(MotDePasseVueController.class)
@AutoConfigureMockMvc(addFilters = false)
class MotDePasseVueControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CompteClientApi client;

    @Test
    @DisplayName("GET /mon-compte/mot-de-passe affiche le formulaire")
    void afficher() throws Exception {
        mvc.perform(get(MotDePasseVueController.CHEMIN))
                .andExpect(status().isOk())
                .andExpect(view().name(MotDePasseVueController.VUE));
    }

    @Test
    @DisplayName("POST avec confirmation différente : formulaire réaffiché, API non appelée")
    void modifier_confirmationDifferente() throws Exception {
        mvc.perform(post(MotDePasseVueController.CHEMIN)
                        .param("motDePasseActuel", "ancien-mot-de-passe")
                        .param("nouveauMotDePasse", "nouveau-mot-de-passe")
                        .param("confirmationMotDePasse", "autre-confirmation-12"))
                .andExpect(status().isOk())
                .andExpect(view().name(MotDePasseVueController.VUE))
                .andExpect(model().attribute(MessagesVue.ERREUR,
                        MotDePasseVueController.MESSAGE_CONFIRMATION_DIFFERENTE));

        verify(client, never()).changerMotDePasse(anyString(), anyString());
    }

    @Test
    @DisplayName("POST valide : redirection avec message de succès")
    void modifier_succes() throws Exception {
        mvc.perform(post(MotDePasseVueController.CHEMIN)
                        .param("motDePasseActuel", "ancien-mot-de-passe")
                        .param("nouveauMotDePasse", "nouveau-mot-de-passe")
                        .param("confirmationMotDePasse", "nouveau-mot-de-passe"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(MotDePasseVueController.CHEMIN))
                .andExpect(flash().attribute(MessagesVue.SUCCES, MotDePasseVueController.MESSAGE_SUCCES));

        verify(client).changerMotDePasse("ancien-mot-de-passe", "nouveau-mot-de-passe");
    }

    @Test
    @DisplayName("POST refusé par l'API (400) : formulaire réaffiché avec le message d'erreur")
    void modifier_refusApi() throws Exception {
        doThrow(new ErreurApiException(400, "Le mot de passe actuel est incorrect"))
                .when(client).changerMotDePasse("faux", "nouveau-mot-de-passe");

        mvc.perform(post(MotDePasseVueController.CHEMIN)
                        .param("motDePasseActuel", "faux")
                        .param("nouveauMotDePasse", "nouveau-mot-de-passe")
                        .param("confirmationMotDePasse", "nouveau-mot-de-passe"))
                .andExpect(status().isOk())
                .andExpect(view().name(MotDePasseVueController.VUE))
                .andExpect(model().attribute(MessagesVue.ERREUR, "Le mot de passe actuel est incorrect"));
    }
}
