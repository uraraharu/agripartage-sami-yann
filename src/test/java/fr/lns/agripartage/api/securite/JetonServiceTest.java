package fr.lns.agripartage.api.securite;

import fr.lns.agripartage.api.compte.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JetonServiceTest {

    private static final String CLE = "0123456789abcdef0123456789abcdef";
    private static final JetonProprietes PROPRIETES = new JetonProprietes(CLE, Duration.ofHours(1));

    private final JetonConfiguration configuration = new JetonConfiguration();

    private String delivrer(JetonProprietes proprietes) {
        return new JetonService(configuration.encodeurJeton(proprietes), proprietes).delivrer("paul", null, "S01");
    }

    private Jwt lire(String jeton) {
        return configuration.decodeurJeton(PROPRIETES).decode(jeton);
    }

    @Test
    @DisplayName("le jeton porte l'identifiant et le titulaire, et expire après la durée prévue")
    void delivrer_contenu() {
        Jwt jeton = lire(delivrer(PROPRIETES));

        assertThat(jeton.getSubject()).isEqualTo("paul");
        assertThat(jeton.getClaimAsString(JetonService.MATRICULE_SALARIE)).isEqualTo("S01");
        assertThat(jeton.hasClaim(JetonService.ID_PERSONNE)).isFalse();
        assertThat(Duration.between(jeton.getIssuedAt(), jeton.getExpiresAt())).isEqualTo(Duration.ofHours(1));
    }

    @Test
    @DisplayName("le jeton porte aussi le rôle lorsque celui-ci est renseigné")
    void delivrer_avecRole() {
        JetonService service = new JetonService(configuration.encodeurJeton(PROPRIETES), PROPRIETES);
        Jwt jeton = lire(service.delivrer("marie", 4, null, Role.TRESORIERE));

        assertThat(jeton.getSubject()).isEqualTo("marie");
        assertThat(jeton.getClaimAsString(JetonService.ID_PERSONNE)).isEqualTo("4");
        assertThat(jeton.getClaimAsString(JetonService.ROLE)).isEqualTo("TRESORIERE");
    }

    @Test
    @DisplayName("un jeton signé avec une autre clé ou modifié est refusé")
    void lire_signatureFausse_refuse() {
        String autreCle = delivrer(new JetonProprietes("x".repeat(32), Duration.ofHours(1)));
        String[] parties = delivrer(PROPRIETES).split("\\.");
        String modifie = parties[0] + "." + autreCle.split("\\.")[1].replaceFirst(".$", "") + "." + parties[2];

        assertThatThrownBy(() -> lire(autreCle)).isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> lire(modifie)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("un jeton expiré ou d'un autre émetteur est refusé")
    void lire_expireOuAutreEmetteur_refuse() {
        Instant maintenant = Instant.now();

        assertThatThrownBy(() -> lire(signer("agripartage", maintenant.minusSeconds(7200), maintenant.minusSeconds(3600))))
                .isInstanceOf(JwtException.class).hasMessageContaining("expired");
        assertThatThrownBy(() -> lire(signer("autre", maintenant, maintenant.plusSeconds(3600))))
                .isInstanceOf(JwtException.class).hasMessageContaining("iss");
    }

    private String signer(String emetteur, Instant emission, Instant expiration) {
        return configuration.encodeurJeton(PROPRIETES).encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().issuer(emetteur).subject("paul").issuedAt(emission).expiresAt(expiration).build()))
                .getTokenValue();
    }

    @Test
    @DisplayName("clé absente ou trop courte, durée nulle : refusées au démarrage, clé jamais affichée")
    void proprietes_controlees() {
        Duration heure = Duration.ofHours(1);
        assertThatThrownBy(() -> new JetonProprietes(null, heure)).hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new JetonProprietes("x".repeat(31), heure))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new JetonProprietes(CLE, Duration.ZERO)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new JetonProprietes(CLE, Duration.ofHours(9)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("8 heures");
        assertThat(new JetonProprietes(CLE, Duration.ofHours(8)).duree()).isEqualTo(Duration.ofHours(8));
        assertThat(PROPRIETES.toString()).doesNotContain(CLE);
    }
}
