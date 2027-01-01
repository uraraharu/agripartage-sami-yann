package fr.lns.agripartage.api.securite;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.commun.AccesRefuseException;
import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.facture.Facture;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneRepository;
import fr.lns.agripartage.api.reservation.Reservation;
import fr.lns.agripartage.web.commun.UtilisateurConnecte;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires des règles d'accès métier S3 : isolation par exploitation, RG6 et RG24.
 */
@ExtendWith(MockitoExtension.class)
class ControleAccesMetierTest {

    private static final String SIRET_GAEC = "81234567800019";
    private static final String SIRET_EARL = "91234567800027";

    @Mock
    private PersonneRepository personneRepository;

    private ControleAccesMetier controle;
    private Exploitation gaec;
    private Exploitation earl;
    private Personne jeanAdherentGaec;
    private Personne paulRepresentantGaec;
    private Personne lucResponsableGaec;
    private Personne marcResponsableEarl;
    private Automoteur moissonneuseLuc;
    private Reservation reservationGaec;
    private Reservation reservationEarlSurMoissonneuseLuc;
    private Facture factureGaec;
    private Facture factureEarl;

    @BeforeEach
    void preparer() {
        controle = new ControleAccesMetier(personneRepository);
        gaec = new Exploitation(SIRET_GAEC, "GAEC des Chênes", FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
        earl = new Exploitation(SIRET_EARL, "EARL du Moulin", FormeJuridique.EARL, LocalDate.of(2021, 5, 10), 2);

        jeanAdherentGaec = creerPersonne(1, "Peyrat", "Jean", gaec, false);
        paulRepresentantGaec = creerPersonne(2, "Guibert", "Paul", gaec, true);
        lucResponsableGaec = creerPersonne(3, "Mazaud", "Luc", gaec, false);
        marcResponsableEarl = creerPersonne(4, "Dupont", "Marc", earl, true);

        Categorie categorie = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        moissonneuseLuc = new Automoteur("MOI-01", "Moissonneuse", categorie, lucResponsableGaec,
                300, new BigDecimal("2000.0"));

        LocalDateTime demande = LocalDateTime.of(2026, 8, 1, 9, 0);
        reservationGaec = new Reservation("R-0101", moissonneuseLuc, jeanAdherentGaec, demande,
                LocalDateTime.of(2026, 8, 10, 8, 0), LocalDateTime.of(2026, 8, 10, 18, 0));
        reservationEarlSurMoissonneuseLuc = new Reservation("R-0102", moissonneuseLuc, marcResponsableEarl, demande,
                LocalDateTime.of(2026, 8, 12, 8, 0), LocalDateTime.of(2026, 8, 12, 18, 0));

        factureGaec = new Facture("2026-0101", gaec, YearMonth.of(2026, 8), LocalDate.of(2026, 9, 5));
        factureEarl = new Facture("2026-0102", earl, YearMonth.of(2026, 8), LocalDate.of(2026, 9, 5));
    }

    @AfterEach
    void nettoyerContexte() {
        SecurityContextHolder.clearContext();
    }

    private static Personne creerPersonne(int id, String nom, String prenom,
                                          Exploitation exploitation, boolean representant) {
        Personne personne = new Personne(nom, prenom, exploitation);
        personne.setEstRepresentant(representant);
        ReflectionTestUtils.setField(personne, "id", id);
        return personne;
    }

    private void authentifierJwt(Personne personne, Role role) {
        when(personneRepository.findById(personne.getId())).thenReturn(Optional.of(personne));
        Jwt jeton = Jwt.withTokenValue("jeton-test")
                .header("alg", "HS256")
                .subject("compte." + personne.getId())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .claim(JetonService.ROLE, role.name())
                .claim(JetonService.ID_PERSONNE, personne.getId())
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(
                jeton, List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
    }

    private static void authentifierSansPersonne(Role role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "utilisateur." + role.name(), null, List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
    }

    @Test
    @DisplayName("Exploitation : un adhérent est limité à sa propre exploitation")
    void verifierAccesExploitation_isoleAdherent() {
        assertThatCode(() -> controle.verifierAccesExploitation(SIRET_EARL)).doesNotThrowAnyException();

        authentifierJwt(jeanAdherentGaec, Role.ADHERENT);
        assertThat(controle.peutVoirExploitation(gaec)).isTrue();
        assertThat(controle.peutVoirExploitation(earl)).isFalse();
        assertThatCode(() -> controle.verifierAccesExploitation(SIRET_GAEC)).doesNotThrowAnyException();
        assertThatThrownBy(() -> controle.verifierAccesExploitation(SIRET_EARL))
                .isInstanceOf(AccesRefuseException.class);

        authentifierSansPersonne(Role.TRESORIERE);
        assertThat(controle.peutVoirExploitation(earl)).isTrue();
        assertThatCode(() -> controle.verifierAccesExploitation(SIRET_EARL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Réservations et bons : l'adhérent est limité à son exploitation, le responsable voit aussi ses matériels")
    void reservationsEtBons_isolationEtResponsable() {
        authentifierJwt(jeanAdherentGaec, Role.ADHERENT);
        assertThat(controle.peutVoirReservation(reservationGaec)).isTrue();
        assertThat(controle.peutVoirReservation(reservationEarlSurMoissonneuseLuc)).isFalse();
        assertThatThrownBy(() -> controle.verifierAccesReservation(reservationEarlSurMoissonneuseLuc))
                .isInstanceOf(AccesRefuseException.class);
        assertThatThrownBy(() -> controle.verifierCreationReservation(marcResponsableEarl))
                .isInstanceOf(AccesRefuseException.class);

        BonTravail bonEarl = new BonTravail("0501", moissonneuseLuc, marcResponsableEarl,
                LocalDate.of(2026, 8, 12), BigDecimal.TEN, new BigDecimal("2000.0"), new BigDecimal("2005.0"));
        assertThat(controle.peutVoirBonTravail(bonEarl)).isFalse();
        assertThatThrownBy(() -> controle.verifierAccesBonTravail(bonEarl)).isInstanceOf(AccesRefuseException.class);

        authentifierJwt(lucResponsableGaec, Role.RESPONSABLE_MATERIEL);
        assertThat(controle.peutVoirReservation(reservationEarlSurMoissonneuseLuc)).isTrue();
        assertThat(controle.peutVoirBonTravail(bonEarl)).isTrue();
    }

    @Test
    @DisplayName("RG24 : seul le responsable du matériel concerné (ou l'administrateur) confirme une réservation")
    void resoudreEtVerifierConfirmateur_respecteRg24() {
        authentifierJwt(lucResponsableGaec, Role.RESPONSABLE_MATERIEL);
        assertThat(controle.resoudreEtVerifierConfirmateur(reservationEarlSurMoissonneuseLuc, null))
                .isEqualTo(lucResponsableGaec.getId());
        assertThat(controle.resoudreEtVerifierConfirmateur(reservationEarlSurMoissonneuseLuc, lucResponsableGaec.getId()))
                .isEqualTo(lucResponsableGaec.getId());
        assertThatThrownBy(() -> controle.resoudreEtVerifierConfirmateur(
                reservationEarlSurMoissonneuseLuc, marcResponsableEarl.getId()))
                .isInstanceOf(AccesRefuseException.class);

        authentifierJwt(marcResponsableEarl, Role.RESPONSABLE_MATERIEL);
        assertThatThrownBy(() -> controle.resoudreEtVerifierConfirmateur(reservationEarlSurMoissonneuseLuc, null))
                .isInstanceOf(AccesRefuseException.class)
                .hasMessageContaining("RG24");

        authentifierJwt(jeanAdherentGaec, Role.ADHERENT);
        assertThatThrownBy(() -> controle.resoudreEtVerifierConfirmateur(reservationGaec, jeanAdherentGaec.getId()))
                .isInstanceOf(AccesRefuseException.class)
                .hasMessageContaining("RG24");

        authentifierSansPersonne(Role.ADMINISTRATEUR);
        assertThat(controle.resoudreEtVerifierConfirmateur(reservationGaec, lucResponsableGaec.getId()))
                .isEqualTo(lucResponsableGaec.getId());
    }

    @Test
    @DisplayName("RG6 : seul le représentant de l'exploitation (ou la trésorière / l'admin) consulte ses factures")
    void factures_respectentRg6() {
        authentifierJwt(jeanAdherentGaec, Role.ADHERENT);
        assertThat(controle.peutVoirFacture(factureGaec)).isFalse();
        assertThatThrownBy(() -> controle.verifierAccesFactureExploitation(SIRET_GAEC))
                .isInstanceOf(AccesRefuseException.class)
                .hasMessageContaining("RG6");

        authentifierJwt(paulRepresentantGaec, Role.ADHERENT);
        assertThat(controle.peutVoirFacture(factureGaec)).isTrue();
        assertThat(controle.peutVoirFacture(factureEarl)).isFalse();
        assertThatCode(() -> controle.verifierAccesFactureExploitation(SIRET_GAEC)).doesNotThrowAnyException();
        assertThatThrownBy(() -> controle.verifierAccesFactureExploitation(SIRET_EARL))
                .isInstanceOf(AccesRefuseException.class);

        authentifierSansPersonne(Role.TRESORIERE);
        assertThat(controle.peutVoirFacture(factureGaec)).isTrue();
        assertThat(controle.peutVoirFacture(factureEarl)).isTrue();
    }

    @Test
    @DisplayName("Session web UtilisateurConnecte : l'identifiant de personne est également extrait")
    void sessionWeb_extraitIdPersonne() {
        when(personneRepository.findById(paulRepresentantGaec.getId())).thenReturn(Optional.of(paulRepresentantGaec));
        UtilisateurConnecte session = new UtilisateurConnecte(
                "rep.paul", paulRepresentantGaec.getId(), null, Role.ADHERENT, "jeton");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                session, null, List.of(new SimpleGrantedAuthority("ROLE_ADHERENT"))));

        assertThat(controle.peutVoirFacture(factureGaec)).isTrue();
        assertThat(controle.peutVoirFacture(factureEarl)).isFalse();
    }
}
