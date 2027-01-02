package fr.lns.agripartage.web.connexion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

/**
 * Sécurité des écrans : connexion par formulaire, session, accès par rôle (S2) et durcissement (S4).
 * S'applique à tout ce qui n'est pas {@code /api/**}. La protection CSRF est active (Thymeleaf ajoute le champ
 * caché à chaque {@code th:action}).
 * <p>
 * Limite documentée : après déconnexion, le jeton JWT déjà émis reste techniquement valable jusqu'à son expiration
 * (8 h au plus) ; via les écrans web, il reste en session serveur et n'est jamais transmis au navigateur.
 */
@Configuration
public class SecuriteWebConfiguration {

    private static final Logger LOG = LoggerFactory.getLogger(SecuriteWebConfiguration.class);
    static final String CHEMIN_DECONNEXION = "/deconnexion";
    /** Appelé par Docker, sans compte (P2). Ne renvoie que l'état, et Caddy le ferme à l'extérieur. */
    static final String CHEMIN_SANTE = "/actuator/health";

    static final String POLITIQUE_CONTENU = "default-src 'self'; script-src 'self'; style-src 'self'; "
            + "img-src 'self' data:; font-src 'self'; form-action 'self'; frame-ancestors 'none'; "
            + "base-uri 'self'; object-src 'none'";
    static final String POLITIQUE_PERMISSIONS = "camera=(), microphone=(), geolocation=()";
    private static final long DUREE_HSTS_SECONDES = 31_536_000L;

    private static final String ADHERENT = "ADHERENT";
    private static final String RESPONSABLE = "RESPONSABLE_MATERIEL";
    private static final String TRESORIERE = "TRESORIERE";
    private static final String MECANICIEN = "MECANICIEN";
    private static final String ADMINISTRATEUR = "ADMINISTRATEUR";

    @Bean
    @Order(2)
    public SecurityFilterChain filtresWeb(HttpSecurity http, ConnexionClientApi client) throws Exception {
        return http
                .authenticationProvider(new AuthentificationParApi(client))
                .authorizeHttpRequests(acces -> acces
                        .requestMatchers(ConnexionVueController.CHEMIN, "/css/**", "/js/**", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, CHEMIN_SANTE).permitAll()
                        .requestMatchers(HttpMethod.GET, "/").authenticated()

                        .requestMatchers("/comptes", "/comptes/**").hasRole(ADMINISTRATEUR)

                        .requestMatchers("/exploitations/nouvelle", "/exploitations/*/modifier",
                                "/exploitations/*/supprimer", "/exploitations/*/membres/**")
                        .hasRole(ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.POST, "/exploitations/**").hasRole(ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.GET, "/exploitations/**")
                        .hasAnyRole(ADHERENT, RESPONSABLE, TRESORIERE, ADMINISTRATEUR)

                        .requestMatchers("/salaries/nouveau", "/salaries/*/modifier",
                                "/salaries/*/supprimer", "/salaries/*/taux/**")
                        .hasRole(ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.POST, "/salaries/**").hasRole(ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.GET, "/salaries/**")
                        .hasAnyRole(TRESORIERE, MECANICIEN, ADMINISTRATEUR)

                        .requestMatchers("/categories/nouvelle", "/categories/*/modifier",
                                "/categories/*/supprimer", "/categories/*/tarifs/**")
                        .hasAnyRole(TRESORIERE, ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.POST, "/categories/**").hasAnyRole(TRESORIERE, ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.GET, "/categories/**")
                        .hasAnyRole(TRESORIERE, RESPONSABLE, ADMINISTRATEUR)

                        .requestMatchers("/materiels/nouveau", "/materiels/*/modifier", "/materiels/*/supprimer")
                        .hasAnyRole(RESPONSABLE, ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.POST, "/materiels/*/etat")
                        .hasAnyRole(RESPONSABLE, MECANICIEN, ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.POST, "/materiels/**").hasAnyRole(RESPONSABLE, ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.GET, "/materiels/**").authenticated()

                        .requestMatchers(HttpMethod.POST, "/reservations/*/confirmer")
                        .hasAnyRole(RESPONSABLE, ADMINISTRATEUR)
                        .requestMatchers("/reservations/**").hasAnyRole(ADHERENT, RESPONSABLE, ADMINISTRATEUR)

                        .requestMatchers("/bons-travail/nouveau", "/bons-travail/*/modifier",
                                "/bons-travail/*/supprimer")
                        .hasAnyRole(ADHERENT, RESPONSABLE, MECANICIEN, ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.POST, "/bons-travail/**")
                        .hasAnyRole(ADHERENT, RESPONSABLE, MECANICIEN, ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.GET, "/bons-travail/**").authenticated()

                        .requestMatchers("/interventions/**", "/pieces/**").hasAnyRole(MECANICIEN, ADMINISTRATEUR)

                        .requestMatchers("/factures/generation", "/factures/*/paiement")
                        .hasAnyRole(TRESORIERE, ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.POST, "/factures/**").hasAnyRole(TRESORIERE, ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.GET, "/factures/**")
                        .hasAnyRole(ADHERENT, RESPONSABLE, TRESORIERE, ADMINISTRATEUR)

                        .anyRequest().authenticated())
                .headers(entetes -> entetes
                        .contentSecurityPolicy(csp -> csp.policyDirectives(POLITIQUE_CONTENU))
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::deny)
                        .contentTypeOptions(Customizer.withDefaults())
                        .referrerPolicy(ref -> ref.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.SAME_ORIGIN))
                        .permissionsPolicyHeader(perm -> perm.policy(POLITIQUE_PERMISSIONS))
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(DUREE_HSTS_SECONDES)))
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

    /** Distingue un compte bloqué, une saisie refusée et une API en panne. */
    private static AuthenticationFailureHandler echecConnexion() {
        return (requete, reponse, e) -> {
            String motif;
            if (e instanceof LockedException) {
                motif = ConnexionVueController.BLOQUE;
            } else if (e instanceof AuthenticationServiceException) {
                LOG.error("Connexion impossible : {}", e.getMessage(), e);
                motif = ConnexionVueController.INDISPONIBLE;
            } else {
                motif = ConnexionVueController.ERREUR;
            }
            reponse.sendRedirect(requete.getContextPath() + ConnexionVueController.CHEMIN + "?" + motif);
        };
    }
}
