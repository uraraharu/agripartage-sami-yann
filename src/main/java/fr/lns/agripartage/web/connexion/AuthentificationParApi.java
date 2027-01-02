package fr.lns.agripartage.web.connexion;

import fr.lns.agripartage.api.connexion.JetonDTO;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.NonAuthentifieException;
import fr.lns.agripartage.web.commun.UtilisateurConnecte;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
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
        String adresseIp = saisie.getDetails() instanceof WebAuthenticationDetails details
                ? details.getRemoteAddress()
                : null;
        JetonDTO jeton = demanderJeton(saisie.getName(), String.valueOf(saisie.getCredentials()), adresseIp);
        UtilisateurConnecte utilisateur = new UtilisateurConnecte(
                jeton.identifiant(), jeton.idPersonne(), jeton.matriculeSalarie(), jeton.role(), jeton.jeton(),
                jeton.motDePasseProvisoire());
        List<GrantedAuthority> autorites = jeton.role() == null
                ? List.of()
                : List.of(new SimpleGrantedAuthority(jeton.role().autorite()));
        return UsernamePasswordAuthenticationToken.authenticated(utilisateur, null, autorites);
    }

    private JetonDTO demanderJeton(String identifiant, String motDePasse, String adresseIp) {
        try {
            JetonDTO jeton = client.connecter(identifiant, motDePasse, adresseIp);
            if (jeton == null || jeton.jeton() == null) {
                throw new AuthenticationServiceException("Réponse de connexion vide");
            }
            return jeton;
        } catch (NonAuthentifieException e) {
            throw new BadCredentialsException(e.getMessage(), e);
        } catch (ErreurApiException e) {
            if (e.getStatut() == HttpStatus.TOO_MANY_REQUESTS.value()) {
                throw new LockedException(e.getMessage(), e);
            }
            throw new AuthenticationServiceException("Connexion à l'API impossible", e);
        } catch (RestClientException e) {
            throw new AuthenticationServiceException("Connexion à l'API impossible", e);
        }
    }

    @Override
    public boolean supports(Class<?> type) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(type);
    }
}
