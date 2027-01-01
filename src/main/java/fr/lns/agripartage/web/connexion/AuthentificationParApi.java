package fr.lns.agripartage.web.connexion;

import fr.lns.agripartage.api.connexion.JetonDTO;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.NonAuthentifieException;
import fr.lns.agripartage.web.commun.UtilisateurConnecte;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.client.RestClientException;

import java.util.List;

/**
 * Vérifie la saisie de la page de connexion auprès de l'API. La session garde l'identité, le rôle et le jeton,
 * jamais le mot de passe.
 */
class AuthentificationParApi implements AuthenticationProvider {

    private final ConnexionClientApi client;

    AuthentificationParApi(ConnexionClientApi client) {
        this.client = client;
    }

    @Override
    public Authentication authenticate(Authentication saisie) {
        JetonDTO jeton = demanderJeton(saisie.getName(), String.valueOf(saisie.getCredentials()));
        UtilisateurConnecte utilisateur = new UtilisateurConnecte(
                jeton.identifiant(), jeton.idPersonne(), jeton.matriculeSalarie(), jeton.role(), jeton.jeton());
        List<GrantedAuthority> autorites = jeton.role() == null
                ? List.of()
                : List.of(new SimpleGrantedAuthority(jeton.role().autorite()));
        return UsernamePasswordAuthenticationToken.authenticated(utilisateur, null, autorites);
    }

    private JetonDTO demanderJeton(String identifiant, String motDePasse) {
        try {
            JetonDTO jeton = client.connecter(identifiant, motDePasse);
            if (jeton == null || jeton.jeton() == null) {
                throw new AuthenticationServiceException("Réponse de connexion vide");
            }
            return jeton;
        } catch (NonAuthentifieException e) {
            throw new BadCredentialsException(e.getMessage(), e);
        } catch (ErreurApiException | RestClientException e) {
            throw new AuthenticationServiceException("Connexion à l'API impossible", e);
        }
    }

    @Override
    public boolean supports(Class<?> type) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(type);
    }
}
