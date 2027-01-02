package fr.lns.agripartage.api.securite;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.lns.agripartage.api.compte.CompteController;
import fr.lns.agripartage.api.connexion.ConnexionController;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

/**
 * Sécurité de l'API : tout {@code /api/**} exige un jeton valide et le rôle autorisé (S2), sauf la connexion.
 * <p>
 * Pas de session ni de cookie : une page ouverte dans le navigateur ne donne aucun accès à l'API. C'est aussi
 * pourquoi la protection CSRF, qui protège les cookies, y est inutile ; elle reste active sur les écrans.
 */
@Configuration
public class SecuriteApiConfiguration {

    private static final String SCHEMA_JETON = "jeton";
    private static final String ADHERENT = "ADHERENT";
    private static final String RESPONSABLE = "RESPONSABLE_MATERIEL";
    private static final String TRESORIERE = "TRESORIERE";
    private static final String MECANICIEN = "MECANICIEN";
    private static final String ADMINISTRATEUR = "ADMINISTRATEUR";

    @Bean
    JwtAuthenticationConverter convertisseurJeton() {
        JwtGrantedAuthoritiesConverter droits = new JwtGrantedAuthoritiesConverter();
        droits.setAuthoritiesClaimName(JetonService.ROLE);
        droits.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(droits);
        return convertisseur;
    }

    @Bean
    @Order(1)
    public SecurityFilterChain filtresApi(HttpSecurity http, ObjectMapper json,
                                          JwtAuthenticationConverter convertisseurJeton) throws Exception {
        RefusAccesJson refus = new RefusAccesJson(json);
        return http
                .securityMatcher("/api/**")
                .authorizeHttpRequests(acces -> acces
                        .requestMatchers(HttpMethod.POST, ConnexionController.CHEMIN).permitAll()
                        .requestMatchers(HttpMethod.PUT, CompteController.CHEMIN_MOT_DE_PASSE).authenticated()
                        .requestMatchers("/api/comptes/**").hasRole(ADMINISTRATEUR)

                        .requestMatchers(HttpMethod.GET, "/api/exploitations/**", "/api/personnes/**")
                        .hasAnyRole(ADHERENT, RESPONSABLE, TRESORIERE, ADMINISTRATEUR)
                        .requestMatchers("/api/exploitations/**", "/api/personnes/**").hasRole(ADMINISTRATEUR)

                        .requestMatchers(HttpMethod.GET, "/api/salaries/**")
                        .hasAnyRole(TRESORIERE, MECANICIEN, ADMINISTRATEUR)
                        .requestMatchers("/api/salaries/**").hasRole(ADMINISTRATEUR)

                        .requestMatchers(HttpMethod.GET, "/api/categories/**").authenticated()
                        .requestMatchers("/api/categories/**").hasAnyRole(TRESORIERE, ADMINISTRATEUR)

                        .requestMatchers(HttpMethod.GET, "/api/materiels/**").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/materiels/*/etat")
                        .hasAnyRole(RESPONSABLE, MECANICIEN, ADMINISTRATEUR)
                        .requestMatchers("/api/materiels/**").hasAnyRole(RESPONSABLE, ADMINISTRATEUR)

                        .requestMatchers(HttpMethod.GET, "/api/reservations/**")
                        .hasAnyRole(ADHERENT, RESPONSABLE, TRESORIERE, ADMINISTRATEUR)
                        .requestMatchers(HttpMethod.PUT, "/api/reservations/*/confirmer")
                        .hasAnyRole(RESPONSABLE, ADMINISTRATEUR)
                        .requestMatchers("/api/reservations/**").hasAnyRole(ADHERENT, RESPONSABLE, ADMINISTRATEUR)

                        .requestMatchers(HttpMethod.GET, "/api/bons-travail/**").authenticated()
                        .requestMatchers("/api/bons-travail/**")
                        .hasAnyRole(ADHERENT, RESPONSABLE, MECANICIEN, ADMINISTRATEUR)

                        .requestMatchers(HttpMethod.GET, "/api/interventions/**")
                        .hasAnyRole(MECANICIEN, RESPONSABLE, TRESORIERE, ADMINISTRATEUR)
                        .requestMatchers("/api/interventions/**", "/api/pieces/**")
                        .hasAnyRole(MECANICIEN, ADMINISTRATEUR)

                        .requestMatchers(HttpMethod.GET, "/api/factures/**")
                        .hasAnyRole(ADHERENT, RESPONSABLE, TRESORIERE, ADMINISTRATEUR)
                        .requestMatchers("/api/factures/**").hasAnyRole(TRESORIERE, ADMINISTRATEUR)

                        .anyRequest().authenticated())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .headers(entetes -> entetes
                        .referrerPolicy(ref -> ref.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)))
                .oauth2ResourceServer(serveur -> serveur
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(convertisseurJeton))
                        .authenticationEntryPoint(refus)
                        .accessDeniedHandler(refus))
                .exceptionHandling(erreurs -> erreurs
                        .authenticationEntryPoint(refus)
                        .accessDeniedHandler(refus))
                .build();
    }

    /** Bouton « Authorize » de Swagger UI, pour y coller un jeton. */
    @Bean
    public OpenAPI documentationApi() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes(SCHEMA_JETON,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(SCHEMA_JETON));
    }
}
