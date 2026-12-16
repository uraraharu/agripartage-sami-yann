package fr.lns.agripartage.intervention;

import fr.lns.agripartage.bontravail.BonTravail;
import fr.lns.agripartage.bontravail.BonTravailService;
import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.categorie.UniteFacturation;
import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.exploitation.FormeJuridique;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.materiel.MaterielRepository;
import fr.lns.agripartage.materiel.OutilAttele;
import fr.lns.agripartage.personne.Personne;
import fr.lns.agripartage.salarie.Poste;
import fr.lns.agripartage.salarie.Salarie;
import fr.lns.agripartage.salarie.SalarieService;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InterventionServiceTest {

    private static final String NUM_FICHE = "A-2026-087";
    private static final LocalDate DATE_INTERVENTION = LocalDate.of(2026, 8, 16);

    @Mock
    private InterventionRepository repository;

    @Mock
    private MaterielRepository materielRepository;

    @Mock
    private SalarieService salarieService;

    @Mock
    private BonTravailService bonTravailService;

    @InjectMocks
    private InterventionService service;

    private static Exploitation gaec() {
        return new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
    }

    private static Automoteur moissonneuse() {
        Categorie cat = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        Personne paul = new Personne("Faure", "Paul", gaec());
        return new Automoteur("MOI-01", "Moissonneuse", cat, paul, 300, new BigDecimal("2314.5"));
    }

    private static Salarie mecanicien() {
        Salarie kevin = new Salarie("S03", "Faure", "Kévin", Poste.MECANICIEN_ATELIER);
        kevin.ajouterTauxHoraire(2026, new BigDecimal("28.00"));
        return kevin;
    }

    private static BonTravail bon(Automoteur moi) {
        Personne jean = new Personne("Peyrat", "Jean", gaec());
        return new BonTravail("0412", moi, jean, LocalDate.of(2026, 8, 14),
                new BigDecimal("18.5"), new BigDecimal("2314.5"), new BigDecimal("2323.0"));
    }

    private static Intervention intervention(Automoteur moi, Salarie kevin) {
        return new Intervention(NUM_FICHE, moi, kevin, DATE_INTERVENTION,
                TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("3.5"));
    }

    @Test
    @DisplayName("lister et listerParMateriel renvoient les interventions")
    void lister_et_listerParMateriel() {
        Automoteur moi = moissonneuse();
        Intervention i = intervention(moi, mecanicien());
        when(repository.findAll(Sort.by("dateIntervention", "numFicheAtelier"))).thenReturn(List.of(i));
        when(materielRepository.findById("MOI-01")).thenReturn(Optional.of(moi));
        when(repository.findByMaterielNumInventaireOrderByDateInterventionAscNumFicheAtelierAsc("MOI-01"))
                .thenReturn(List.of(i));

        assertThat(service.lister()).containsExactly(i);
        assertThat(service.listerParMateriel("MOI-01")).containsExactly(i);
    }

    @Nested
    @DisplayName("Recherche")
    class Recherche {

        @Test
        @DisplayName("trouver renvoie l'intervention existante")
        void trouver_existante_renvoieIntervention() {
            Intervention i = intervention(moissonneuse(), mecanicien());
            when(repository.findAvecDetailsByNumFicheAtelier(NUM_FICHE)).thenReturn(Optional.of(i));

            assertThat(service.trouver(NUM_FICHE)).isEqualTo(i);
        }

        @Test
        @DisplayName("trouver lève 404 si la fiche n'existe pas")
        void trouver_inconnue_leveException() {
            when(repository.findAvecDetailsByNumFicheAtelier(NUM_FICHE)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.trouver(NUM_FICHE))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Aucune intervention avec le numéro " + NUM_FICHE);
        }
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("crée une réparation après casse valide avec son bon et sa franchise")
        void creer_casseValide_enregistre() {
            Automoteur moi = moissonneuse();
            Salarie kevin = mecanicien();
            BonTravail bon = bon(moi);
            InterventionDTO dto = new InterventionDTO(
                    NUM_FICHE, DATE_INTERVENTION, TypeIntervention.REPARATION_CASSE,
                    new BigDecimal("3.5"), "Courroie batteur", "MOI-01", "S03",
                    "0412", new BigDecimal("150.00"), null);

            when(materielRepository.findById("MOI-01")).thenReturn(Optional.of(moi));
            when(salarieService.trouver("S03")).thenReturn(kevin);
            when(bonTravailService.trouver("0412")).thenReturn(bon);
            when(repository.existsById(NUM_FICHE)).thenReturn(false);
            when(repository.save(any(Intervention.class))).thenAnswer(inv -> inv.getArgument(0));

            Intervention creee = service.creer(dto);

            assertThat(creee.getNumFicheAtelier()).isEqualTo(NUM_FICHE);
            assertThat(creee.getBonTravail()).isEqualTo(bon);
            assertThat(creee.getMontantFranchise()).isEqualByComparingTo("150.00");
            assertThat(creee.coutMainOeuvre()).isEqualByComparingTo("98.00");
            verify(repository).save(creee);
        }

        @Test
        @DisplayName("refuse un doublon de numéro de fiche")
        void creer_doublon_leveException() {
            Automoteur moi = moissonneuse();
            Salarie kevin = mecanicien();
            InterventionDTO dto = new InterventionDTO(
                    NUM_FICHE, DATE_INTERVENTION, TypeIntervention.ENTRETIEN_PREVENTIF,
                    new BigDecimal("2.0"), null, "MOI-01", "S03", null, null, null);

            when(materielRepository.findById("MOI-01")).thenReturn(Optional.of(moi));
            when(salarieService.trouver("S03")).thenReturn(kevin);
            when(repository.existsById(NUM_FICHE)).thenReturn(true);

            assertThatThrownBy(() -> service.creer(dto))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Une intervention avec le numéro " + NUM_FICHE + " existe déjà");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("refuse si le matériel ou le salarié est absent du DTO ou introuvable")
        void creer_liensAbsentsOuInconnus_leveException() {
            InterventionDTO sansMateriel = new InterventionDTO(
                    NUM_FICHE, DATE_INTERVENTION, TypeIntervention.ENTRETIEN_PREVENTIF,
                    BigDecimal.ONE, null, " ", "S03", null, null, null);
            assertThatThrownBy(() -> service.creer(sansMateriel))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le numéro d'inventaire du matériel est obligatoire (RG38)");

            InterventionDTO sansSalarie = new InterventionDTO(
                    NUM_FICHE, DATE_INTERVENTION, TypeIntervention.ENTRETIEN_PREVENTIF,
                    BigDecimal.ONE, null, "MOI-01", null, null, null, null);
            when(materielRepository.findById("MOI-01")).thenReturn(Optional.of(moissonneuse()));
            assertThatThrownBy(() -> service.creer(sansSalarie))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le matricule du salarié est obligatoire (RG38)");
        }
    }

    @Nested
    @DisplayName("Modification et suppression")
    class ModificationSuppression {

        @Test
        @DisplayName("modifier met à jour l'intervention et refuse de changer de matériel (RG38)")
        void modifier_valideEtMaterielFige() {
            Automoteur moi = moissonneuse();
            Salarie kevin = mecanicien();
            BonTravail bon = bon(moi);
            Intervention existante = intervention(moi, kevin);
            when(repository.findAvecDetailsByNumFicheAtelier(NUM_FICHE)).thenReturn(Optional.of(existante));
            when(salarieService.trouver("S03")).thenReturn(kevin);
            when(bonTravailService.trouver("0412")).thenReturn(bon);

            Intervention modifiee = service.modifier(NUM_FICHE, new InterventionDTO(
                    NUM_FICHE, DATE_INTERVENTION, TypeIntervention.REPARATION_CASSE,
                    new BigDecimal("4.0"), "Casse réparée", "MOI-01", "S03",
                    "0412", new BigDecimal("150.00"), null));

            assertThat(modifiee.getType()).isEqualTo(TypeIntervention.REPARATION_CASSE);
            assertThat(modifiee.getDureeHeures()).isEqualByComparingTo("4.00");

            assertThatThrownBy(() -> service.modifier(NUM_FICHE, new InterventionDTO(
                    NUM_FICHE, DATE_INTERVENTION, TypeIntervention.ENTRETIEN_PREVENTIF,
                    BigDecimal.ONE, null, "TRA-01", "S03", null, null, null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Le matériel d'une intervention ne peut pas être modifié (RG38)");
        }

        @Test
        @DisplayName("modifier refuse une incohérence entre l'URL et le corps")
        void modifier_numFicheIncoherent_leveException() {
            assertThatThrownBy(() -> service.modifier(NUM_FICHE, new InterventionDTO(
                    "A-2026-999", DATE_INTERVENTION, TypeIntervention.ENTRETIEN_PREVENTIF,
                    BigDecimal.ONE, null, "MOI-01", "S03", null, null, null)))
                    .isInstanceOf(IllegalArgumentException.class);
            verify(repository, never()).findAvecDetailsByNumFicheAtelier(any());
        }

        @Test
        @DisplayName("supprimer supprime l'intervention existante ou lève 404")
        void supprimer_nominaleEtInconnue() {
            Intervention existante = intervention(moissonneuse(), mecanicien());
            when(repository.findAvecDetailsByNumFicheAtelier(NUM_FICHE)).thenReturn(Optional.of(existante));

            service.supprimer(NUM_FICHE);
            verify(repository).delete(existante);

            when(repository.findAvecDetailsByNumFicheAtelier("A-2026-999")).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.supprimer("A-2026-999"))
                    .isInstanceOf(RessourceIntrouvableException.class);
        }
    }
}
