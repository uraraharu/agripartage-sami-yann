package fr.lns.agripartage.api.connexion;

import fr.lns.agripartage.api.commun.AuthentificationRefuseeException;
import fr.lns.agripartage.api.commun.TropDeTentativesException;
import fr.lns.agripartage.api.compte.Compte;
import fr.lns.agripartage.api.compte.CompteRepository;
import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.securite.JetonService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ConnexionServiceTest {

    private static final String MOT_DE_PASSE = "tracteur-bleu-42";
    private static final String IP = "198.51.100.10";

    private final CompteRepository repository = mock(CompteRepository.class);
    private final JetonService jetons = mock(JetonService.class);
    private final PasswordEncoder encodeur = spy(new BCryptPasswordEncoder(4));
    private final LimiteurTentatives limiteur = new LimiteurTentatives(
            Clock.fixed(Instant.parse("2027-01-02T10:00:00Z"), ZoneOffset.UTC));
    private ConnexionService service;

    @BeforeEach
    void preparer() {
        service = new ConnexionService(repository, encodeur, jetons, limiteur);
        when(repository.findByIdentifiant(any())).thenReturn(Optional.empty());
        Compte paul = new Compte("paul", encodeur.encode(MOT_DE_PASSE),
                new Salarie("S01", "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN));
        when(repository.findByIdentifiant("paul")).thenReturn(Optional.of(paul));
        when(jetons.delivrer("paul", null, "S01", Role.MECANICIEN)).thenReturn("le-jeton");
    }

    private void verifierRefus(String identifiant, String motDePasse) {
        assertThatThrownBy(() -> service.connecter(new DemandeConnexionDTO(identifiant, motDePasse), IP))
                .isInstanceOf(AuthentificationRefuseeException.class)
                .hasMessage("Identifiant ou mot de passe incorrect");
        verifyNoInteractions(jetons);
    }

    @Test
    @DisplayName("bon mot de passe : jeton au nom du titulaire, identifiant insensible à la casse")
    void connecter_accepte() {
        assertThat(service.connecter(new DemandeConnexionDTO(" Paul ", MOT_DE_PASSE), IP))
                .isEqualTo(new JetonDTO("le-jeton", "paul", null, "S01", Role.MECANICIEN, true));
    }

    @Test
    @DisplayName("mauvais mot de passe, mot de passe ou identifiant absent : même refus")
    void connecter_refuse() {
        verifierRefus("paul", "autre-mot-de-passe");
        verifierRefus("paul", null);
        verifierRefus(null, null);
    }

    @Test
    @DisplayName("identifiant inconnu : même refus, et une empreinte est quand même comparée")
    void connecter_inconnu_memeTravail() {
        verifierRefus("inconnu", MOT_DE_PASSE);

        verify(encodeur).matches(eq(MOT_DE_PASSE), anyString());
    }

    @Test
    @DisplayName("5 échecs bloquent la 6e tentative même avec le bon mot de passe, mais pas depuis une autre IP")
    void connecter_cinqEchecs_bloque() {
        for (int i = 0; i < 5; i++) {
            verifierRefus("paul", "faux-mot-de-passe");
        }

        assertThatThrownBy(() -> service.connecter(new DemandeConnexionDTO("paul", MOT_DE_PASSE), IP))
                .isInstanceOf(TropDeTentativesException.class)
                .hasMessage(LimiteurTentatives.MESSAGE_BLOQUE);

        assertThat(service.connecter(new DemandeConnexionDTO("paul", MOT_DE_PASSE), "198.51.100.99"))
                .isEqualTo(new JetonDTO("le-jeton", "paul", null, "S01", Role.MECANICIEN, true));
    }

    @Test
    @DisplayName("ni mot de passe ni jeton dans les toString")
    void toString_sansSecret() {
        assertThat(new DemandeConnexionDTO("paul", MOT_DE_PASSE).toString()).doesNotContain(MOT_DE_PASSE);
        assertThat(new JetonDTO("le-jeton", "paul", null, "S01").toString()).doesNotContain("le-jeton");
    }
}
