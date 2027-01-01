package fr.lns.agripartage.api.securite;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/** Hachage des mots de passe (BCrypt), signature et vérification des jetons (HS256). */
@Configuration
@EnableConfigurationProperties(JetonProprietes.class)
public class JetonConfiguration {

    private static final String ALGORITHME = "HmacSHA256";

    @Bean
    public PasswordEncoder encodeurMotDePasse() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JwtEncoder encodeurJeton(JetonProprietes proprietes) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(cle(proprietes)));
    }

    /** Vérifie la signature, l'expiration et l'émetteur. */
    @Bean
    public JwtDecoder decodeurJeton(JetonProprietes proprietes) {
        NimbusJwtDecoder decodeur = NimbusJwtDecoder.withSecretKey(cle(proprietes))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decodeur.setJwtValidator(JwtValidators.createDefaultWithIssuer(JetonService.EMETTEUR));
        return decodeur;
    }

    private static SecretKey cle(JetonProprietes proprietes) {
        return new SecretKeySpec(proprietes.cle().getBytes(StandardCharsets.UTF_8), ALGORITHME);
    }
}
