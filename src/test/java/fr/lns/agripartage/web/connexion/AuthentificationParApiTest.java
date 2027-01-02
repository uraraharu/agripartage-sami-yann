package fr.lns.agripartage.web.connexion;

import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.api.connexion.JetonDTO;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.NonAuthentifieException;
import fr.lns.agripartage.web.commun.UtilisateurConnecte;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.client.ResourceAccessException;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthentificationParApiTest {

    private final ConnexionClientApi client = mock(ConnexionClientApi.class);
    private final AuthentificationParApi authentification = new AuthentificationParApi(client);
    private final Authentication saisie =
            UsernamePasswordAuthenticationToken.unauthenticated("Paul", "tracteur-bleu-42");

    @Test
    @DisplayName("acceptée : la session garde l'identité et le jeton, pas le mot de passe")
    void acceptee() {
        when(client.connecter("Paul", "tracteur-bleu-42", null))
                .thenReturn(new JetonDTO("le-jeton", "paul", null, "S01", Role.MECANICIEN, true));

        Authentication connexion = authentification.authenticate(saisie);

        assertThat(connexion.isAuthenticated()).isTrue();
        assertThat(connexion.getName()).isEqualTo("paul");
        assertThat(connexion.getCredentials()).isNull();
        assertThat(connexion.getAuthorities()).extracting("authority").containsExactly("ROLE_MECANICIEN");
        assertThat(connexion.getPrincipal())
                .isEqualTo(new UtilisateurConnecte("paul", null, "S01", Role.MECANICIEN, "le-jeton", true));
    }

    @Test
    @DisplayName("mot de passe refusé par l'API")
    void refusee() {
        when(client.connecter("Paul", "tracteur-bleu-42", null)).thenThrow(new NonAuthentifieException("refus"));

        assertThatThrownBy(() -> authentification.authenticate(saisie)).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("trop de tentatives (429) : traduit en compte bloqué")
    void bloquee() {
        when(client.connecter("Paul", "tracteur-bleu-42", null))
                .thenThrow(new ErreurApiException(429, "Trop de tentatives"));

        assertThatThrownBy(() -> authentification.authenticate(saisie)).isInstanceOf(LockedException.class);
    }

    static Stream<RuntimeException> pannes() {
        return Stream.of(new ResourceAccessException("Connection refused"), new ErreurApiException(500, "Erreur"));
    }

    @ParameterizedTest
    @MethodSource("pannes")
    @DisplayName("API en panne : ce n'est pas la faute du mot de passe")
    void apiEnPanne(RuntimeException panne) {
        when(client.connecter("Paul", "tracteur-bleu-42", null)).thenThrow(panne);

        assertThatThrownBy(() -> authentification.authenticate(saisie))
                .isInstanceOf(AuthenticationServiceException.class);
    }

    @Test
    @DisplayName("réponse vide de l'API : traitée comme une panne")
    void reponseVide() {
        assertThatThrownBy(() -> authentification.authenticate(saisie))
                .isInstanceOf(AuthenticationServiceException.class);
    }
}
