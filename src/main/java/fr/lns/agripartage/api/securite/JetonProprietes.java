package fr.lns.agripartage.api.securite;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Propriétés {@code agripartage.jeton.*}. Contrôlées au démarrage : sans clé assez longue, l'application
 * ne démarre pas (une clé faible permettrait de fabriquer de faux jetons).
 *
 * @param cle   clé secrète de signature, lue dans l'environnement ({@code JWT_SECRET})
 * @param duree durée de validité d'un jeton
 */
@ConfigurationProperties(prefix = "agripartage.jeton")
public record JetonProprietes(String cle, Duration duree) {

    static final int OCTETS_MIN_CLE = 32;

    public JetonProprietes {
        if (cle == null || cle.isBlank() || cle.getBytes(StandardCharsets.UTF_8).length < OCTETS_MIN_CLE) {
            throw new IllegalArgumentException("La clé de signature des jetons (variable JWT_SECRET) doit compter au moins "
                    + OCTETS_MIN_CLE + " caractères");
        }
        if (duree == null || !duree.isPositive()) {
            throw new IllegalArgumentException("La durée de validité des jetons doit être strictement positive");
        }
    }

    @Override
    public String toString() {
        return "JetonProprietes[duree=" + duree + "]";
    }
}
