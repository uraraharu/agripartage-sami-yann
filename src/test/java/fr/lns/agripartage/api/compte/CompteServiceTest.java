package fr.lns.agripartage.api.compte;

import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneService;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.salarie.SalarieService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CompteServiceTest {

    private static final String MOT_DE_PASSE = "tracteur-bleu-42";
    private static final int COUT_BCRYPT_RAPIDE = 4;

    @Mock
    private CompteRepository repository;
    @Mock
    private PersonneService personneService;
    @Mock
    private SalarieService salarieService;

    private final PasswordEncoder encodeur = new BCryptPasswordEncoder(COUT_BCRYPT_RAPIDE);
    private CompteService service;

    @BeforeEach
    void preparer() {
        service = new CompteService(repository, personneService, salarieService, encodeur);
        when(repository.save(any(Compte.class))).thenAnswer(appel -> appel.getArgument(0));
        when(salarieService.trouver("S01"))
                .thenReturn(new Salarie("S01", "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN));
        when(personneService.trouver(2)).thenReturn(new Personne("Durand", "Anne", new Exploitation(
                "81234567800019", "GAEC", FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3)));
    }

    private static CompteDTO pour(String motDePasse, Integer idPersonne, String matricule) {
        return new CompteDTO(null, null, motDePasse, idPersonne, matricule);
    }

    private void verifierRefus(CompteDTO donnees, Class<? extends Exception> type, String message) {
        assertThatThrownBy(() -> service.creer(donnees)).isInstanceOf(type).hasMessageContaining(message);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("creer : le mot de passe est haché, le salarié devient titulaire")
    void creer_salarie_motDePasseHache() {
        Compte compte = service.creer(pour(MOT_DE_PASSE, null, "S01"));

        assertThat(compte.getEmpreinteMotDePasse()).isNotEqualTo(MOT_DE_PASSE);
        assertThat(encodeur.matches(MOT_DE_PASSE, compte.getEmpreinteMotDePasse())).isTrue();
        assertThat(compte.getSalarie().getMatricule()).isEqualTo("S01");
    }

    @Test
    @DisplayName("creer : la personne devient titulaire (rôle explicite ou ADHERENT par défaut)")
    void creer_personne() {
        assertThat(service.creer(pour(MOT_DE_PASSE, 2, " ")).getPersonne().getNom()).isEqualTo("Durand");
        Compte tresoriere = service.creer(new CompteDTO(null, null, MOT_DE_PASSE, 2, null, Role.TRESORIERE));
        assertThat(tresoriere.getRole()).isEqualTo(Role.TRESORIERE);
    }

    @Test
    @DisplayName("creer : ni aucun titulaire, ni les deux")
    void creer_titulaireAmbigu_refuse() {
        verifierRefus(pour(MOT_DE_PASSE, null, null), IllegalArgumentException.class, "une personne ou à un salarié");
        verifierRefus(pour(MOT_DE_PASSE, 2, "S01"), IllegalArgumentException.class, "une personne ou à un salarié");
    }

    @Test
    @DisplayName("creer : mot de passe de 12 caractères à 72 octets")
    void creer_longueurMotDePasse() {
        verifierRefus(pour(null, null, "S01"), IllegalArgumentException.class, "au moins 12");
        verifierRefus(pour("a".repeat(11), null, "S01"), IllegalArgumentException.class, "au moins 12");
        verifierRefus(pour(" ".repeat(12), null, "S01"), IllegalArgumentException.class, "au moins 12");
        verifierRefus(pour("é".repeat(37), null, "S01"), IllegalArgumentException.class, "trop long");

        assertThat(service.creer(pour("a".repeat(12), null, "S01"))).isNotNull();
        assertThat(service.creer(pour("é".repeat(36), null, "S01"))).isNotNull();
    }

    @Test
    @DisplayName("creer : titulaire ayant déjà un compte")
    void creer_doublon_refuse() {
        when(repository.existsBySalarieMatricule("S01")).thenReturn(true);
        verifierRefus(pour(MOT_DE_PASSE, null, "S01"), IllegalStateException.class, "salarié a déjà un compte");
        when(repository.existsByPersonneId(any())).thenReturn(true);
        verifierRefus(pour(MOT_DE_PASSE, 2, null), IllegalStateException.class, "personne a déjà un compte");
    }

    @Test
    @DisplayName("creer : identifiant généré depuis le nom du titulaire, celui reçu est ignoré")
    void creer_identifiantGenere() {
        assertThat(service.creer(pour(MOT_DE_PASSE, 2, null)).getIdentifiant()).isEqualTo("anne.durand");
        assertThat(service.creer(new CompteDTO(null, "pirate", MOT_DE_PASSE, null, "S01")).getIdentifiant())
                .isEqualTo("paul.martin");
    }

    @Test
    @DisplayName("creer : un homonyme reçoit un chiffre à la fin de son identifiant")
    void creer_homonyme() {
        when(repository.existsByIdentifiant("paul.martin")).thenReturn(true);

        assertThat(service.creer(pour(MOT_DE_PASSE, null, "S01")).getIdentifiant()).isEqualTo("paul.martin2");
    }

    @Test
    @DisplayName("trouver : compte inconnu")
    void trouver_inconnu() {
        when(repository.findAvecTitulaireById(9)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.trouver(9)).isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    @DisplayName("compte initial : créé dans une base vide, sans titulaire")
    void compteInitial_baseVide_cree() {
        when(repository.count()).thenReturn(0L);

        assertThat(service.creerAdministrationSiAucunCompte("admin", MOT_DE_PASSE)).isTrue();

        verify(repository).save(any(Compte.class));
    }

    @Test
    @DisplayName("compte initial : rien si la base a déjà un compte ou si aucun mot de passe n'est fourni")
    void compteInitial_nonCree() {
        when(repository.count()).thenReturn(1L);
        new CompteInitial(service, new CompteInitialProprietes("admin", MOT_DE_PASSE))
                .run(new DefaultApplicationArguments());
        when(repository.count()).thenReturn(0L);
        new CompteInitial(service, new CompteInitialProprietes("admin", " ")).run(new DefaultApplicationArguments());

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("changerMotDePasse : vérifie l'actuel, contrôle la longueur et refuse l'identique")
    void changerMotDePasse() {
        Compte compte = new Compte("paul", encodeur.encode(MOT_DE_PASSE),
                new Salarie("S01", "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN));
        when(repository.findByIdentifiant("paul")).thenReturn(Optional.of(compte));

        assertThatThrownBy(() -> service.changerMotDePasse("paul", "mauvais-mot-de-passe", "nouveau-mot-de-passe"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Le mot de passe actuel est incorrect");
        assertThatThrownBy(() -> service.changerMotDePasse("paul", MOT_DE_PASSE, "trop-court"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("au moins 12");
        assertThatThrownBy(() -> service.changerMotDePasse("paul", MOT_DE_PASSE, MOT_DE_PASSE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("différent");
        verify(repository, never()).save(any());

        service.changerMotDePasse(" Paul ", MOT_DE_PASSE, "nouveau-tracteur-99");

        assertThat(encodeur.matches("nouveau-tracteur-99", compte.getEmpreinteMotDePasse())).isTrue();
        assertThat(encodeur.matches(MOT_DE_PASSE, compte.getEmpreinteMotDePasse())).isFalse();
        verify(repository).save(compte);
    }

    @Test
    @DisplayName("changerMotDePasse : compte inconnu refusé")
    void changerMotDePasse_inconnu() {
        when(repository.findByIdentifiant("inconnu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changerMotDePasse("inconnu", MOT_DE_PASSE, "nouveau-tracteur-99"))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    @DisplayName("aucun mot de passe dans les toString")
    void toString_sansMotDePasse() {
        assertThat(pour(MOT_DE_PASSE, null, "S01").toString()).doesNotContain(MOT_DE_PASSE);
        assertThat(new CompteInitialProprietes("admin", MOT_DE_PASSE).toString()).doesNotContain(MOT_DE_PASSE);
        assertThat(new ChangementMotDePasseDTO(MOT_DE_PASSE, "nouveau-tracteur-99").toString())
                .doesNotContain(MOT_DE_PASSE, "nouveau-tracteur-99");
        assertThat(new ReinitialisationMotDePasseDTO(MOT_DE_PASSE).toString()).doesNotContain(MOT_DE_PASSE);
    }

    @Test
    @DisplayName("reinitialiserMotDePasse : nouveau mot de passe haché et provisoire, sans demander l'ancien")
    void reinitialiserMotDePasse() {
        Compte compte = new Compte("paul.martin", encodeur.encode(MOT_DE_PASSE),
                new Salarie("S01", "Martin", "Paul", Poste.CHAUFFEUR_MECANICIEN));
        compte.changerMotDePasse(encodeur.encode(MOT_DE_PASSE));
        when(repository.findAvecTitulaireById(5)).thenReturn(Optional.of(compte));

        service.reinitialiserMotDePasse(5, "provisoire-2027", "admin");

        assertThat(encodeur.matches("provisoire-2027", compte.getEmpreinteMotDePasse())).isTrue();
        assertThat(compte.isMotDePasseProvisoire()).isTrue();
        verify(repository).save(compte);
    }

    @Test
    @DisplayName("reinitialiserMotDePasse : trop court, compte inconnu ou son propre compte, refusé")
    void reinitialiserMotDePasse_refuse() {
        when(repository.findAvecTitulaireById(1))
                .thenReturn(Optional.of(Compte.administration("admin", encodeur.encode(MOT_DE_PASSE))));
        when(repository.findAvecTitulaireById(9)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reinitialiserMotDePasse(1, "trop-court", "autre"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("au moins 12");
        assertThatThrownBy(() -> service.reinitialiserMotDePasse(1, "provisoire-2027", "admin"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("votre propre mot de passe");
        assertThatThrownBy(() -> service.reinitialiserMotDePasse(9, "provisoire-2027", "admin"))
                .isInstanceOf(RessourceIntrouvableException.class);
        verify(repository, never()).save(any());
    }
}
