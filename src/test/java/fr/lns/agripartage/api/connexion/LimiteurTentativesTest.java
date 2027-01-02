package fr.lns.agripartage.api.connexion;

import fr.lns.agripartage.api.commun.TropDeTentativesException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LimiteurTentativesTest {

    private static final Instant DEPART = Instant.parse("2027-01-02T10:00:00Z");

    private final HorlogeMutable horloge = new HorlogeMutable(DEPART);
    private final LimiteurTentatives limiteur = new LimiteurTentatives(horloge);

    @Test
    @DisplayName("4 échecs : pas encore bloqué ; au 5e échec : bloqué pour 15 minutes")
    void cinqEchecs_bloqueQuinzeMinutes() {
        for (int i = 0; i < 4; i++) {
            limiteur.enregistrerEchec("paul", "198.51.100.10");
            assertThatCode(() -> limiteur.verifierNonBloque("paul", "198.51.100.10")).doesNotThrowAnyException();
        }

        limiteur.enregistrerEchec("paul", "198.51.100.10");

        assertThatThrownBy(() -> limiteur.verifierNonBloque(" Paul ", "198.51.100.10"))
                .isInstanceOf(TropDeTentativesException.class)
                .hasMessage(LimiteurTentatives.MESSAGE_BLOQUE)
                .satisfies(e -> assertThat(((TropDeTentativesException) e).getDelaiSecondes()).isEqualTo(900L));
    }

    @Test
    @DisplayName("blocage par identifiant et IP : une autre IP ou un autre identifiant reste autorisé")
    void blocageIsoleParCoupleIdentifiantIp() {
        for (int i = 0; i < 5; i++) {
            limiteur.enregistrerEchec("paul", "198.51.100.10");
        }

        assertThatCode(() -> limiteur.verifierNonBloque("paul", "198.51.100.11")).doesNotThrowAnyException();
        assertThatCode(() -> limiteur.verifierNonBloque("marie", "198.51.100.10")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("après 15 minutes, le blocage est levé et le compteur repart à zéro")
    void apresQuinzeMinutes_debloque() {
        for (int i = 0; i < 5; i++) {
            limiteur.enregistrerEchec("paul", "198.51.100.10");
        }

        horloge.avancer(Duration.ofMinutes(14).plusSeconds(59));
        assertThatThrownBy(() -> limiteur.verifierNonBloque("paul", "198.51.100.10"))
                .isInstanceOf(TropDeTentativesException.class);

        horloge.avancer(Duration.ofSeconds(1));
        assertThatCode(() -> limiteur.verifierNonBloque("paul", "198.51.100.10")).doesNotThrowAnyException();

        limiteur.enregistrerEchec("paul", "198.51.100.10");
        assertThatCode(() -> limiteur.verifierNonBloque("paul", "198.51.100.10")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("une connexion réussie remet le compteur à zéro")
    void reinitialiser_effaceEchecs() {
        for (int i = 0; i < 4; i++) {
            limiteur.enregistrerEchec("paul", "198.51.100.10");
        }
        limiteur.reinitialiser("paul", "198.51.100.10");

        for (int i = 0; i < 4; i++) {
            limiteur.enregistrerEchec("paul", "198.51.100.10");
        }
        assertThatCode(() -> limiteur.verifierNonBloque("paul", "198.51.100.10")).doesNotThrowAnyException();
    }

    private static final class HorlogeMutable extends Clock {
        private Instant maintenant;

        private HorlogeMutable(Instant depart) {
            this.maintenant = depart;
        }

        void avancer(Duration duree) {
            this.maintenant = this.maintenant.plus(duree);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return maintenant;
        }
    }
}
