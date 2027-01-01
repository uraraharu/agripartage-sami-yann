package fr.lns.agripartage.api.securite;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.security.web.SecurityFilterChain;

/**
 * Sécurité de l'API : tout {@code /api/**} exige un jeton, sauf la connexion.
 * <p>
 * Pas de session ni de cookie : une page ouverte dans le navigateur ne donne aucun accès à l'API. C'est aussi
 * pourquoi la protection CSRF, qui protège les cookies, y est inutile ; elle reste active sur les écrans.
 */
@Configuration
public class SecuriteApiConfiguration {

    private static final String SCHEMA_JETON = "jeton";

    @Bean
    @Order(1)
    public SecurityFilterChain filtresApi(HttpSecurity http, ObjectMapper json) throws Exception {
        RefusAccesJson refus = new RefusAccesJson(json);
        return http
                .securityMatcher("/api/**")
                .authorizeHttpRequests(acces -> acces
                        .requestMatchers(HttpMethod.POST, ConnexionController.CHEMIN).permitAll()
                        .anyRequest().authenticated())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .oauth2ResourceServer(serveur -> serveur
                        .jwt(jwt -> { })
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
