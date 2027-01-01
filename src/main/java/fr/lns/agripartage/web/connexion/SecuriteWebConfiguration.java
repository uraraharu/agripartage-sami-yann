package fr.lns.agripartage.web.connexion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

/**
 * Sécurité des écrans : connexion par formulaire et session. S'applique à tout ce qui n'est pas {@code /api/**}.
 * La protection CSRF est active (Thymeleaf ajoute le champ caché à chaque {@code th:action}).
 */
@Configuration
public class SecuriteWebConfiguration {

    private static final Logger LOG = LoggerFactory.getLogger(SecuriteWebConfiguration.class);
    static final String CHEMIN_DECONNEXION = "/deconnexion";

    @Bean
    @Order(2)
    public SecurityFilterChain filtresWeb(HttpSecurity http, ConnexionClientApi client) throws Exception {
        return http
                .authenticationProvider(new AuthentificationParApi(client))
                .authorizeHttpRequests(acces -> acces
                        .requestMatchers(ConnexionVueController.CHEMIN, "/css/**", "/error").permitAll()
                        .anyRequest().authenticated())
                .formLogin(formulaire -> formulaire
                        .loginPage(ConnexionVueController.CHEMIN)
                        .usernameParameter("identifiant")
                        .passwordParameter("motDePasse")
                        .failureHandler(echecConnexion()))
                .logout(deconnexion -> deconnexion
                        .logoutUrl(CHEMIN_DECONNEXION)
                        .logoutSuccessUrl(ConnexionVueController.CHEMIN + "?" + ConnexionVueController.DECONNECTE))
                .build();
    }

    /** Distingue une saisie refusée d'une API en panne, pour ne pas accuser à tort le mot de passe. */
    private static AuthenticationFailureHandler echecConnexion() {
        return (requete, reponse, e) -> {
            boolean panne = e instanceof AuthenticationServiceException;
            if (panne) {
                LOG.error("Connexion impossible : {}", e.getMessage(), e);
            }
            String motif = panne ? ConnexionVueController.INDISPONIBLE : ConnexionVueController.ERREUR;
            reponse.sendRedirect(requete.getContextPath() + ConnexionVueController.CHEMIN + "?" + motif);
        };
    }
}
