package fr.lns.agripartage.api.intervention;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.materiel.EtatMateriel;
import fr.lns.agripartage.api.materiel.Materiel;
import fr.lns.agripartage.api.materiel.OutilAttele;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InterventionTest {

    private static final String NUM_FICHE = "A-2026-087";
    private static final LocalDate DATE_BON = LocalDate.of(2026, 8, 14);
    private static final LocalDate DATE_INTERVENTION = LocalDate.of(2026, 8, 16);

    private static Exploitation gaec() {
        return new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
    }

    private static Automoteur moissonneuse() {
        Categorie cat = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        Personne paul = new Personne("Faure", "Paul", gaec());
        return new Automoteur("MOI-01", "Moissonneuse", cat, paul, 300, new BigDecimal("2314.5"));
    }

    private static OutilAttele charrue() {
        Categorie cat = new Categorie("Charrue", UniteFacturation.HECTARE);
        Personne paul = new Personne("Faure", "Paul", gaec());
        return new OutilAttele("CHA-01", "Charrue 4 corps", cat, paul, new BigDecimal("1.60"), 110);
    }

    private static Salarie mecanicien() {
        return new Salarie("S03", "Faure", "Kévin", Poste.MECANICIEN_ATELIER);
    }

    private static BonTravail bonSur(Materiel materiel) {
        Personne jean = new Personne("Peyrat", "Jean", gaec());
        return new BonTravail("0412", materiel, jean, DATE_BON,
                new BigDecimal("18.5"), new BigDecimal("2314.5"), new BigDecimal("2323.0"));
    }

    @Nested
    @DisplayName("Création et types d'intervention (RG38, RG39)")
    class Creation {

        @Test
        @DisplayName("un entretien préventif valide conserve ses données et normalise la durée à 2 décimales")
        void creation_entretienPreventif_valide() {
            Automoteur materiel = moissonneuse();
            Salarie kevin = mecanicien();

            Intervention intervention = new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("3.5"));

            assertThat(intervention.getNumFicheAtelier()).isEqualTo(NUM_FICHE);
            assertThat(intervention.getMateriel()).isEqualTo(materiel);
            assertThat(intervention.getSalarie()).isEqualTo(kevin);
            assertThat(intervention.getDateIntervention()).isEqualTo(DATE_INTERVENTION);
            assertThat(intervention.getType()).isEqualTo(TypeIntervention.ENTRETIEN_PREVENTIF);
            assertThat(intervention.getDureeHeures()).isEqualByComparingTo("3.50");
            assertThat(intervention.getDureeHeures().scale()).isEqualTo(2);
            assertThat(intervention.getBonTravail()).isNull();
            assertThat(intervention.getMontantFranchise()).isNull();
            assertThat(intervention.getDescription()).isNull();
        }

        @Test
        @DisplayName("une réparation de panne est autorisée sur un matériel en panne")
        void creation_reparationPanneSurMaterielEnPanne_valide() {
            Automoteur materiel = moissonneuse();
            materiel.setEtat(EtatMateriel.EN_PANNE);
            Salarie chauffeurMec = new Salarie("S02", "Brousse", "Thomas", Poste.CHAUFFEUR_MECANICIEN);

            Intervention intervention = new Intervention("A-2026-088", materiel, chauffeurMec,
                    DATE_INTERVENTION, TypeIntervention.REPARATION_PANNE, new BigDecimal("2.00"));

            assertThat(intervention.getType()).isEqualTo(TypeIntervention.REPARATION_PANNE);
            assertThat(intervention.getSalarie()).isEqualTo(chauffeurMec);
        }

        @Test
        @DisplayName("les libellés des types d'intervention correspondent au dictionnaire des données (RG39)")
        void typeIntervention_libelles() {
            assertThat(TypeIntervention.ENTRETIEN_PREVENTIF.getLibelle()).isEqualTo("entretien préventif");
            assertThat(TypeIntervention.REPARATION_PANNE.getLibelle()).isEqualTo("réparation de panne");
            assertThat(TypeIntervention.REPARATION_CASSE.getLibelle()).isEqualTo("réparation après casse");
        }

        @ParameterizedTest(name = "numéro de fiche refusé : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"A-2026-87", "B-2026-087", "A-26-087", "A-2026-0871", " A-2026-087 "})
        void creation_numFicheInvalide_leveException(String numFiche) {
            assertThatThrownBy(() -> new Intervention(numFiche, moissonneuse(), mecanicien(),
                    DATE_INTERVENTION, TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("1.5")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le numéro de fiche d'atelier doit respecter le format A-AAAA-NNN (ex. A-2026-087) : " + numFiche);
        }

        @Test
        @DisplayName("le matériel, le salarié, la date et le type sont obligatoires (RG38, RG39)")
        void creation_champsObligatoiresAbsents_leveException() {
            Automoteur materiel = moissonneuse();
            Salarie kevin = mecanicien();

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, null, kevin, DATE_INTERVENTION,
                    TypeIntervention.ENTRETIEN_PREVENTIF, BigDecimal.ONE))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le matériel de l'intervention est obligatoire (RG38)");

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, null, DATE_INTERVENTION,
                    TypeIntervention.ENTRETIEN_PREVENTIF, BigDecimal.ONE))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le salarié intervenant est obligatoire (RG38)");

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, kevin, null,
                    TypeIntervention.ENTRETIEN_PREVENTIF, BigDecimal.ONE))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La date d'intervention est obligatoire");

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    null, BigDecimal.ONE))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le type d'intervention est obligatoire (RG39)");
        }
    }

    @Nested
    @DisplayName("Durée et description")
    class DureeEtDescription {

        @Test
        @DisplayName("la durée doit être strictement positive et comporter au plus 2 décimales")
        void creation_dureeInvalide_leveException() {
            Automoteur materiel = moissonneuse();
            Salarie kevin = mecanicien();

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.ENTRETIEN_PREVENTIF, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La durée de l'intervention est obligatoire");

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.ENTRETIEN_PREVENTIF, BigDecimal.ZERO))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La durée de l'intervention doit être strictement positive");

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("-0.5")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La durée de l'intervention doit être strictement positive");

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("1.234")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La durée de l'intervention ne doit pas comporter plus de 2 décimales");

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("1000.00")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La durée de l'intervention ne doit pas dépasser 999.99");
        }

        @Test
        @DisplayName("la description est facultative, nettoyée, et limitée à 500 caractères")
        void setDescription_validation() {
            Intervention intervention = new Intervention(NUM_FICHE, moissonneuse(), mecanicien(),
                    DATE_INTERVENTION, TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("1.5"));

            intervention.setDescription("  Vidange et graissage  ");
            assertThat(intervention.getDescription()).isEqualTo("Vidange et graissage");

            intervention.setDescription("   ");
            assertThat(intervention.getDescription()).isNull();

            intervention.setDescription("A".repeat(500));
            assertThat(intervention.getDescription()).hasSize(500);

            assertThatThrownBy(() -> intervention.setDescription("A".repeat(501)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La description de l'intervention ne doit pas dépasser 500 caractères");
        }
    }

    @Nested
    @DisplayName("Réparation après casse (RG40, RG41)")
    class Casse {

        @Test
        @DisplayName("une réparation après casse avec bon du même matériel et franchise est acceptée")
        void creation_casseValide_enregistree() {
            Automoteur materiel = moissonneuse();
            BonTravail bon = bonSur(materiel);

            Intervention casse = new Intervention(NUM_FICHE, materiel, mecanicien(), DATE_INTERVENTION,
                    TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), bon, new BigDecimal("150"));

            assertThat(casse.getBonTravail()).isEqualTo(bon);
            assertThat(casse.getMontantFranchise()).isEqualByComparingTo("150.00");
            assertThat(casse.getMontantFranchise().scale()).isEqualTo(2);
        }

        @Test
        @DisplayName("une réparation après casse sans bon de travail est refusée (RG40)")
        void creation_casseSansBon_leveException() {
            Automoteur materiel = moissonneuse();

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, mecanicien(), DATE_INTERVENTION,
                    TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), null, new BigDecimal("150.00")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Une réparation après casse doit être rattachée au bon de travail concerné (RG40)");
        }

        @Test
        @DisplayName("une réparation après casse sans franchise ou avec franchise invalide est refusée (RG41)")
        void creation_casseSansFranchiseValide_leveException() {
            Automoteur materiel = moissonneuse();
            BonTravail bon = bonSur(materiel);
            Salarie kevin = mecanicien();

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), bon, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Une réparation après casse entraîne une franchise obligatoire (RG41)");

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), bon, BigDecimal.ZERO))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le montant de la franchise doit être strictement positif (RG41)");

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), bon, new BigDecimal("150.123")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le montant de la franchise ne doit pas comporter plus de 2 décimales");
        }

        @Test
        @DisplayName("le bon rattaché à une casse doit concerner le même matériel que l'intervention (RG40)")
        void creation_casseBonAutreMateriel_leveException() {
            Automoteur moissonneuse = moissonneuse();
            OutilAttele charrue = charrue();
            Personne jean = new Personne("Peyrat", "Jean", gaec());
            BonTravail bonCharrue = new BonTravail("0413", charrue, jean, DATE_BON,
                    new BigDecimal("4.0"), null, null);

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, moissonneuse, mecanicien(), DATE_INTERVENTION,
                    TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), bonCharrue, new BigDecimal("150.00")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le bon de travail 0413 porte sur un autre matériel que l'intervention (RG40)");
        }

        @Test
        @DisplayName("un entretien ou une panne refuse un bon de travail ou une franchise")
        void creation_nonCasseAvecBonOuFranchise_leveException() {
            Automoteur materiel = moissonneuse();
            BonTravail bon = bonSur(materiel);
            Salarie kevin = mecanicien();

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.REPARATION_PANNE, new BigDecimal("2.0"), bon, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le bon de travail et la franchise ne concernent que les réparations après casse (RG40, RG41)");

            assertThatThrownBy(() -> new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("2.0"), null, new BigDecimal("50.00")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le bon de travail et la franchise ne concernent que les réparations après casse (RG40, RG41)");
        }
    }

    @Nested
    @DisplayName("Modification et coût de main-d'œuvre")
    class ModificationEtCout {

        @Test
        @DisplayName("modifier permet de passer d'une panne à une casse et inversement de façon atomique")
        void modifier_transitionsType_valide() {
            Automoteur materiel = moissonneuse();
            BonTravail bon = bonSur(materiel);
            Salarie kevin = mecanicien();
            Intervention intervention = new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.REPARATION_PANNE, new BigDecimal("2.0"));

            intervention.modifier(kevin, DATE_INTERVENTION, TypeIntervention.REPARATION_CASSE,
                    new BigDecimal("3.5"), "Remplacement courroie", bon, new BigDecimal("150.00"));

            assertThat(intervention.getType()).isEqualTo(TypeIntervention.REPARATION_CASSE);
            assertThat(intervention.getBonTravail()).isEqualTo(bon);
            assertThat(intervention.getMontantFranchise()).isEqualByComparingTo("150.00");
            assertThat(intervention.getDescription()).isEqualTo("Remplacement courroie");

            assertThatThrownBy(() -> intervention.modifier(kevin, DATE_INTERVENTION,
                    TypeIntervention.ENTRETIEN_PREVENTIF, BigDecimal.ZERO, "Invalid", null, null))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(intervention.getType()).isEqualTo(TypeIntervention.REPARATION_CASSE);
            assertThat(intervention.getDureeHeures()).isEqualByComparingTo("3.50");
        }

        @Test
        @DisplayName("coutMainOeuvre utilise le taux horaire du mécanicien pour l'année de l'intervention")
        void coutMainOeuvre_tauxPresent_calcule() {
            Salarie kevin = mecanicien();
            kevin.ajouterTauxHoraire(2026, new BigDecimal("28.00"));
            Intervention intervention = new Intervention(NUM_FICHE, moissonneuse(), kevin,
                    DATE_INTERVENTION, TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("3.5"));

            assertThat(intervention.coutMainOeuvreCalculable()).isTrue();
            assertThat(intervention.coutMainOeuvre()).isEqualByComparingTo("98.00");
        }

        @Test
        @DisplayName("coutMainOeuvre lève une exception si le taux horaire manque pour l'année")
        void coutMainOeuvre_tauxAbsent_leveException() {
            Intervention intervention = new Intervention(NUM_FICHE, moissonneuse(), mecanicien(),
                    DATE_INTERVENTION, TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("3.5"));

            assertThat(intervention.coutMainOeuvreCalculable()).isFalse();
            assertThatThrownBy(intervention::coutMainOeuvre)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Aucun taux horaire pour le salarié « S03 » en 2026");
        }
    }

    @Nested
    @DisplayName("Identité")
    class Identite {

        @Test
        @DisplayName("deux interventions de même numéro de fiche sont égales")
        void equals_memeNumero_egales() {
            Automoteur materiel = moissonneuse();
            Salarie kevin = mecanicien();
            Intervention a = new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION,
                    TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("1.0"));
            Intervention b = new Intervention(NUM_FICHE, materiel, kevin, DATE_INTERVENTION.plusDays(1),
                    TypeIntervention.REPARATION_PANNE, new BigDecimal("2.0"));

            assertThat(a).isEqualTo(b);
            assertThat(a.hashCode()).isEqualTo(b.hashCode());
        }

        @Test
        @DisplayName("toString affiche le numéro, la date et le type")
        void toString_contientInfosPrincipales() {
            Intervention intervention = new Intervention(NUM_FICHE, moissonneuse(), mecanicien(),
                    DATE_INTERVENTION, TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("3.5"));

            assertThat(intervention.toString())
                    .isEqualTo("Intervention{numFicheAtelier='A-2026-087', dateIntervention=2026-08-16, type=ENTRETIEN_PREVENTIF}");
        }
    }
}
