package fr.lns.agripartage.web.commun;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Horloge des écrans (date du jour proposée dans les formulaires, jours de retard affichés).
 * Injectée plutôt que {@code LocalDate.now()} pour que les tests fixent la date.
 */
@Configuration
public class HorlogeConfiguration {

    @Bean
    public Clock horloge() {
        return Clock.systemDefaultZone();
    }
}
