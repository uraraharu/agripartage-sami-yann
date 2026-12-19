package fr.lns.agripartage.api.facture;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.bontravail.BonTravailService;
import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.ExploitationService;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.materiel.OutilAttele;
import fr.lns.agripartage.api.personne.Personne;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FactureServiceTest {

    private static final String SIRET = "81234567800019";
    private static final String NUM_FACTURE = "2026-0214";
    private static final YearMonth AOUT_2026 = YearMonth.of(2026, 8);
    private static final LocalDate EMISSION = LocalDate.of(2026, 9, 5);

    @Mock
    private FactureRepository repository;

    @Mock
    private ExploitationService exploitationService;

    @Mock
    private BonTravailService bonTravailService;

    @InjectMocks
    private FactureService service;

    private Exploitation gaec;
    private BonTravail bon0398;
    private BonTravail bon0399;

    @BeforeEach
    void setUp() {
        gaec = new Exploitation(SIRET, "GAEC des Trois Chênes", FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
        Personne jean = new Personne("Peyrat", "Jean", gaec);
        Categorie categorie = new Categorie("Broyeur", UniteFacturation.HEURE);
        categorie.ajouterTarif(2026, new BigDecimal("46.00"));
        OutilAttele broyeur = new OutilAttele("BRO-01", "Broyeur", categorie, jean, new BigDecimal("2.50"), 90);
        bon0398 = new BonTravail("0398", broyeur, jean, LocalDate.of(2026, 8, 3), new BigDecimal("3"), null, null);
        bon0399 = new BonTravail("0399", broyeur, jean, LocalDate.of(2026, 8, 4), BigDecimal.ONE, null, null);
    }

    private Facture factureAout() {
        return new Facture(NUM_FACTURE, gaec, AOUT_2026, EMISSION);
    }

    private static FactureDTO dto(String numFacture, String siret, YearMonth mois, LocalDate emission,
                                  List<String> numBons) {
        return new FactureDTO(numFacture, emission, mois, siret, numBons,
                null, null, null, null, null, null, null, null, null);
    }

    @Nested
    @DisplayName("Lecture")
    class Lecture {

        @Test
        @DisplayName("lister trie par numéro")
        void lister_trieParNumero() {
            List<Facture> factures = List.of(factureAout());
            when(repository.findAll(Sort.by("numFacture"))).thenReturn(factures);

            assertThat(service.lister()).isSameAs(factures);
        }

        @Test
        @DisplayName("listerParExploitation vérifie l'existence de l'exploitation")
        void listerParExploitation_renvoieFactures() {
            List<Facture> factures = List.of(factureAout());
            when(exploitationService.trouver(SIRET)).thenReturn(gaec);
            when(repository.findByExploitationSiretOrderByMoisFactureAsc(SIRET)).thenReturn(factures);

            assertThat(service.listerParExploitation(" " + SIRET + " ")).isSameAs(factures);
        }

        @Test
        @DisplayName("trouver un numéro inconnu lève une exception")
        void trouver_inconnu_leveException() {
            when(repository.findAvecDetailsByNumFacture("2026-9999")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.trouver("2026-9999"))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Aucune facture avec le numéro 2026-9999");
        }
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("la facture est créée avec ses bons ; vides et doublons sont ignorés")
        void creer_avecBons_enregistree() {
            when(exploitationService.trouver(SIRET)).thenReturn(gaec);
            when(repository.existsById(NUM_FACTURE)).thenReturn(false);
            when(repository.existsByExploitationSiretAndMoisFacture(SIRET, AOUT_2026)).thenReturn(false);
            when(bonTravailService.trouver("0398")).thenReturn(bon0398);
            when(bonTravailService.trouver("0399")).thenReturn(bon0399);
            when(repository.save(any(Facture.class))).thenAnswer(invocation -> invocation.getArgument(0));

            Facture facture = service.creer(dto(NUM_FACTURE, SIRET, AOUT_2026, EMISSION,
                    Arrays.asList("0398", " 0399 ", "0398", " ", null)));

            assertThat(facture.getBons()).containsExactly(bon0398, bon0399);
            assertThat(bon0398.getFacture()).isSameAs(facture);
            assertThat(facture.totalHT()).isEqualByComparingTo("184.00");
        }

        @Test
        @DisplayName("sans date d'émission, la date du jour est utilisée")
        void creer_sansDateEmission_dateDuJour() {
            LocalDate aujourdhui = LocalDate.now();
            YearMonth moisPrecedent = YearMonth.from(aujourdhui).minusMonths(1);
            String numero = aujourdhui.getYear() + "-0001";
            when(exploitationService.trouver(SIRET)).thenReturn(gaec);
            when(repository.save(any(Facture.class))).thenAnswer(invocation -> invocation.getArgument(0));

            Facture facture = service.creer(dto(numero, SIRET, moisPrecedent, null, null));

            assertThat(facture.getDateEmission()).isEqualTo(aujourdhui);
            assertThat(facture.getBons()).isEmpty();
        }

        @Test
        @DisplayName("un numéro déjà utilisé est refusé")
        void creer_numeroExistant_leveException() {
            when(exploitationService.trouver(SIRET)).thenReturn(gaec);
            when(repository.existsById(NUM_FACTURE)).thenReturn(true);

            assertThatThrownBy(() -> service.creer(dto(NUM_FACTURE, SIRET, AOUT_2026, EMISSION, null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Une facture avec le numéro 2026-0214 existe déjà");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("une deuxième facture pour la même exploitation et le même mois est refusée (RG45)")
        void creer_moisDejaFacture_leveException() {
            when(exploitationService.trouver(SIRET)).thenReturn(gaec);
            when(repository.existsByExploitationSiretAndMoisFacture(SIRET, AOUT_2026)).thenReturn(true);

            assertThatThrownBy(() -> service.creer(dto(NUM_FACTURE, SIRET, AOUT_2026, EMISSION, null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("L'exploitation 81234567800019 a déjà une facture pour le mois 2026-08 (RG45)");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("le SIRET est obligatoire")
        void creer_sansSiret_leveException() {
            assertThatThrownBy(() -> service.creer(dto(NUM_FACTURE, "  ", AOUT_2026, EMISSION, null)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le SIRET de l'exploitation facturée est obligatoire (RG45)");
        }

        @Test
        @DisplayName("un bon déjà facturé fait échouer la création (la transaction est annulée) (RG46)")
        void creer_bonDejaFacture_leveException() {
            new Facture("2026-0200", gaec, AOUT_2026, EMISSION).ajouterBon(bon0398);
            when(exploitationService.trouver(SIRET)).thenReturn(gaec);
            when(repository.save(any(Facture.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(bonTravailService.trouver("0398")).thenReturn(bon0398);

            assertThatThrownBy(() -> service.creer(dto(NUM_FACTURE, SIRET, AOUT_2026, EMISSION, List.of("0398"))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("(RG46)");
            assertThat(bon0398.getFacture().getNumFacture()).isEqualTo("2026-0200");
        }

        @Test
        @DisplayName("les bons sont ajoutés à la facture renvoyée par save (copie gérée par JPA)")
        void creer_bonsAjoutesALaFactureEnregistree() {
            Facture copieGeree = factureAout();
            when(exploitationService.trouver(SIRET)).thenReturn(gaec);
            when(repository.save(any(Facture.class))).thenReturn(copieGeree);
            when(bonTravailService.trouver("0398")).thenReturn(bon0398);

            Facture facture = service.creer(dto(NUM_FACTURE, SIRET, AOUT_2026, EMISSION, List.of("0398")));

            assertThat(facture).isSameAs(copieGeree);
            assertThat(bon0398.getFacture()).isSameAs(copieGeree);
        }
    }

    @Nested
    @DisplayName("Génération de la facture mensuelle")
    class Generation {

        @Test
        @DisplayName("la facture reprend tous les bons à facturer du mois, sous le numéro suivant de l'année")
        void generer_bonsDuMois_numeroSuivant() {
            when(exploitationService.trouver(SIRET)).thenReturn(gaec);
            when(bonTravailService.listerAFacturer(SIRET, AOUT_2026)).thenReturn(List.of(bon0398, bon0399));
            when(repository.findTopByNumFactureStartingWithOrderByNumFactureDesc("2026-"))
                    .thenReturn(Optional.of(new Facture("2026-0213", gaec, YearMonth.of(2026, 7), EMISSION)));
            when(repository.save(any(Facture.class))).thenAnswer(invocation -> invocation.getArgument(0));

            Facture facture = service.genererFactureMensuelle(SIRET, AOUT_2026, EMISSION);

            assertThat(facture.getNumFacture()).isEqualTo("2026-0214");
            assertThat(facture.getMoisFacture()).isEqualTo(AOUT_2026);
            assertThat(facture.getDateEmission()).isEqualTo(EMISSION);
            assertThat(facture.getBons()).containsExactly(bon0398, bon0399);
            assertThat(facture.totalHT()).isEqualByComparingTo("184.00");
        }

        @Test
        @DisplayName("sans facture dans l'année d'émission, la numérotation repart à 0001")
        void generer_premiereFactureDeLAnnee_numero0001() {
            when(exploitationService.trouver(SIRET)).thenReturn(gaec);
            when(bonTravailService.listerAFacturer(SIRET, AOUT_2026)).thenReturn(List.of(bon0398));
            when(repository.findTopByNumFactureStartingWithOrderByNumFactureDesc("2026-")).thenReturn(Optional.empty());
            when(repository.save(any(Facture.class))).thenAnswer(invocation -> invocation.getArgument(0));

            Facture facture = service.genererFactureMensuelle(SIRET, AOUT_2026, EMISSION);

            assertThat(facture.getNumFacture()).isEqualTo("2026-0001");
        }

        @Test
        @DisplayName("sans bon à facturer, aucune facture n'est créée")
        void generer_aucunBon_leveException() {
            when(exploitationService.trouver(SIRET)).thenReturn(gaec);
            when(bonTravailService.listerAFacturer(SIRET, AOUT_2026)).thenReturn(List.of());

            assertThatThrownBy(() -> service.genererFactureMensuelle(SIRET, AOUT_2026, EMISSION))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Aucun bon à facturer pour l'exploitation 81234567800019 en 2026-08");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("une deuxième facture pour le même mois est refusée (RG45)")
        void generer_moisDejaFacture_leveException() {
            when(exploitationService.trouver(SIRET)).thenReturn(gaec);
            when(repository.existsByExploitationSiretAndMoisFacture(SIRET, AOUT_2026)).thenReturn(true);

            assertThatThrownBy(() -> service.genererFactureMensuelle(SIRET, AOUT_2026, EMISSION))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("L'exploitation 81234567800019 a déjà une facture pour le mois 2026-08 (RG45)");
            verify(bonTravailService, never()).listerAFacturer(any(), any());
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("le mois est obligatoire")
        void generer_sansMois_leveException() {
            when(exploitationService.trouver(SIRET)).thenReturn(gaec);

            assertThatThrownBy(() -> service.genererFactureMensuelle(SIRET, null, EMISSION))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le mois à facturer est obligatoire (RG45)");
        }
    }

    @Test
    @DisplayName("enregistrerPaiement marque la facture payée (RG52)")
    void enregistrerPaiement_facturePayee() {
        Facture facture = factureAout();
        when(repository.findAvecDetailsByNumFacture(NUM_FACTURE)).thenReturn(Optional.of(facture));

        Facture payee = service.enregistrerPaiement(NUM_FACTURE, LocalDate.of(2026, 9, 28));

        assertThat(payee.getDatePaiement()).isEqualTo(LocalDate.of(2026, 9, 28));
    }

    @Test
    @DisplayName("supprimer une facture non payée libère ses bons")
    void supprimer_nonPayee_bonsLiberes() {
        Facture facture = factureAout();
        facture.ajouterBon(bon0398);
        when(repository.findAvecDetailsByNumFacture(NUM_FACTURE)).thenReturn(Optional.of(facture));

        service.supprimer(NUM_FACTURE);

        assertThat(bon0398.estFacture()).isFalse();
        verify(repository).delete(facture);
    }

    @Test
    @DisplayName("une facture payée ne peut pas être supprimée")
    void supprimer_payee_leveException() {
        Facture facture = factureAout();
        facture.enregistrerPaiement(LocalDate.of(2026, 9, 28));
        when(repository.findAvecDetailsByNumFacture(NUM_FACTURE)).thenReturn(Optional.of(facture));

        assertThatThrownBy(() -> service.supprimer(NUM_FACTURE)).isInstanceOf(IllegalStateException.class);
        verify(repository, never()).delete(any());
    }
}
