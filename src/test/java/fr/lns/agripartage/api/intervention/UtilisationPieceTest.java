package fr.lns.agripartage.api.intervention;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.categorie.Categorie;
import fr.lns.agripartage.api.categorie.UniteFacturation;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.FormeJuridique;
import fr.lns.agripartage.api.materiel.Automoteur;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.piece.Piece;
import fr.lns.agripartage.api.salarie.Poste;
import fr.lns.agripartage.api.salarie.Salarie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UtilisationPieceTest {

    private static Exploitation gaec() {
        return new Exploitation("81234567800019", "GAEC des Trois Chênes",
                FormeJuridique.GAEC, LocalDate.of(2020, 3, 15), 3);
    }

    private static Automoteur moissonneuse() {
        Categorie cat = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        Personne paul = new Personne("Faure", "Paul", gaec());
        return new Automoteur("MOI-01", "Moissonneuse", cat, paul, 300, new BigDecimal("2314.5"));
    }

    private static Salarie mecanicienAvecTaux(int annee, String taux) {
        Salarie kevin = new Salarie("S03", "Faure", "Kévin", Poste.MECANICIEN_ATELIER);
        kevin.ajouterTauxHoraire(annee, new BigDecimal(taux));
        return kevin;
    }

    private static Intervention interventionEn(Automoteur moi, Salarie salarie, LocalDate date, String numFiche) {
        return new Intervention(numFiche, moi, salarie, date,
                TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("3.5"));
    }

    @Nested
    @DisplayName("Ajout et prélèvement de stock (RG42, RG43, RG44)")
    class AjoutEtStock {

        @Test
        @DisplayName("utiliserPiece fige le prix catalogue, diminue le stock et calcule le sous-total (exemple doc D)")
        void utiliserPiece_nominale_figePrixEtBaisseStock() {
            Automoteur moi = moissonneuse();
            Salarie kevin = mecanicienAvecTaux(2026, "28.00");
            Personne jean = new Personne("Peyrat", "Jean", gaec());
            BonTravail bon = new BonTravail("0412", moi, jean, LocalDate.of(2026, 8, 14),
                    new BigDecimal("18.5"), new BigDecimal("2314.5"), new BigDecimal("2323.0"));
            Intervention fiche = new Intervention("A-2026-087", moi, kevin, LocalDate.of(2026, 8, 16),
                    TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), bon, new BigDecimal("150.00"));

            Piece courroie = new Piece("84455012", "Courroie", new BigDecimal("186.40"), 3);
            Piece graisse = new Piece("GR-400", "Cartouche de graisse", new BigDecimal("9.80"), 10);

            UtilisationPiece u1 = fiche.utiliserPiece(courroie, 1);
            UtilisationPiece u2 = fiche.utiliserPiece(graisse, 2);

            assertThat(courroie.getQuantiteStock()).isEqualTo(2);
            assertThat(graisse.getQuantiteStock()).isEqualTo(8);
            assertThat(u1.getPrixUnitaireApplique()).isEqualByComparingTo("186.40");
            assertThat(u2.getPrixUnitaireApplique()).isEqualByComparingTo("9.80");
            assertThat(u2.sousTotal()).isEqualByComparingTo("19.60");
            assertThat(fiche.coutPieces()).isEqualByComparingTo("206.00");
            assertThat(fiche.coutTotal()).isEqualByComparingTo("304.00");

            // RG43 : un changement ultérieur du prix catalogue ne modifie pas le coût de l'intervention
            courroie.setPrixUnitaire(new BigDecimal("250.00"));
            graisse.setPrixUnitaire(new BigDecimal("15.00"));

            assertThat(u1.getPrixUnitaireApplique()).isEqualByComparingTo("186.40");
            assertThat(fiche.coutPieces()).isEqualByComparingTo("206.00");
        }

        @Test
        @DisplayName("la liste des utilisations est non modifiable")
        void getUtilisationsPieces_nonModifiable() {
            Intervention fiche = interventionEn(moissonneuse(), mecanicienAvecTaux(2026, "28.00"),
                    LocalDate.of(2026, 8, 16), "A-2026-087");
            Piece courroie = new Piece("84455012", "Courroie", new BigDecimal("186.40"), 3);
            UtilisationPiece u = fiche.utiliserPiece(courroie, 1);

            assertThatThrownBy(() -> fiche.getUtilisationsPieces().add(u))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @ParameterizedTest(name = "quantité refusée : {0}")
        @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
        void utiliserPiece_quantiteNonPositive_leveException(int quantite) {
            Intervention fiche = interventionEn(moissonneuse(), mecanicienAvecTaux(2026, "28.00"),
                    LocalDate.of(2026, 8, 16), "A-2026-087");
            Piece courroie = new Piece("84455012", "Courroie", new BigDecimal("186.40"), 3);

            assertThatThrownBy(() -> fiche.utiliserPiece(courroie, quantite))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité utilisée doit être strictement positive (RG42)");
            assertThat(courroie.getQuantiteStock()).isEqualTo(3);
            assertThat(fiche.getUtilisationsPieces()).isEmpty();
        }

        @Test
        @DisplayName("utiliserPiece refuse un stock insuffisant sans créer d'utilisation (RG44)")
        void utiliserPiece_stockInsuffisant_leveException() {
            Intervention fiche = interventionEn(moissonneuse(), mecanicienAvecTaux(2026, "28.00"),
                    LocalDate.of(2026, 8, 16), "A-2026-087");
            Piece courroie = new Piece("84455012", "Courroie", new BigDecimal("186.40"), 1);

            assertThatThrownBy(() -> fiche.utiliserPiece(courroie, 2))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Stock insuffisant pour la pièce 84455012 : demandé 2, disponible 1 (RG44)");
            assertThat(courroie.getQuantiteStock()).isEqualTo(1);
            assertThat(fiche.getUtilisationsPieces()).isEmpty();
        }

        @Test
        @DisplayName("utiliserPiece refuse null ou un doublon de pièce sur la même intervention")
        void utiliserPiece_nullOuDoublon_leveException() {
            Intervention fiche = interventionEn(moissonneuse(), mecanicienAvecTaux(2026, "28.00"),
                    LocalDate.of(2026, 8, 16), "A-2026-087");
            Piece courroie = new Piece("84455012", "Courroie", new BigDecimal("186.40"), 5);
            fiche.utiliserPiece(courroie, 1);

            assertThatThrownBy(() -> fiche.utiliserPiece(null, 1))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La pièce est obligatoire (RG42)");

            assertThatThrownBy(() -> fiche.utiliserPiece(courroie, 1))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("La pièce 84455012 est déjà enregistrée sur l'intervention A-2026-087");
            assertThat(courroie.getQuantiteStock()).isEqualTo(4);
        }
    }

    @Nested
    @DisplayName("Modification et retrait de pièce")
    class ModificationEtRetrait {

        @Test
        @DisplayName("modifierQuantitePiece ajuste le stock à la hausse ou à la baisse et garde le prix figé")
        void modifierQuantitePiece_ajusteStockEtGardePrixFige() {
            Intervention fiche = interventionEn(moissonneuse(), mecanicienAvecTaux(2026, "28.00"),
                    LocalDate.of(2026, 8, 16), "A-2026-087");
            Piece graisse = new Piece("GR-400", "Cartouche de graisse", new BigDecimal("9.80"), 10);
            UtilisationPiece u = fiche.utiliserPiece(graisse, 2);
            graisse.setPrixUnitaire(new BigDecimal("12.00"));

            // Hausse de 2 à 5 -> prélève 3 de plus -> stock 5
            fiche.modifierQuantitePiece(graisse, 5);
            assertThat(u.getQuantiteUtilisee()).isEqualTo(5);
            assertThat(graisse.getQuantiteStock()).isEqualTo(5);
            assertThat(u.getPrixUnitaireApplique()).isEqualByComparingTo("9.80");

            // Baisse de 5 à 3 -> restitue 2 -> stock 7
            fiche.modifierQuantitePiece(graisse, 3);
            assertThat(u.getQuantiteUtilisee()).isEqualTo(3);
            assertThat(graisse.getQuantiteStock()).isEqualTo(7);

            // Hausse impossible (demande 12, +9 alors que stock=7) -> laisse inchangé
            assertThatThrownBy(() -> fiche.modifierQuantitePiece(graisse, 12))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(u.getQuantiteUtilisee()).isEqualTo(3);
            assertThat(graisse.getQuantiteStock()).isEqualTo(7);
        }

        @Test
        @DisplayName("retirerPiece supprime l'utilisation et restitue le stock à la pièce")
        void retirerPiece_restitueStock() {
            Intervention fiche = interventionEn(moissonneuse(), mecanicienAvecTaux(2026, "28.00"),
                    LocalDate.of(2026, 8, 16), "A-2026-087");
            Piece graisse = new Piece("GR-400", "Cartouche de graisse", new BigDecimal("9.80"), 10);
            fiche.utiliserPiece(graisse, 2);

            fiche.retirerPiece(graisse);

            assertThat(fiche.getUtilisationsPieces()).isEmpty();
            assertThat(graisse.getQuantiteStock()).isEqualTo(10);
            assertThat(fiche.coutPieces()).isEqualByComparingTo("0.00");

            assertThatThrownBy(() -> fiche.retirerPiece(graisse))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La pièce GR-400 n'est pas utilisée sur l'intervention A-2026-087");
        }
    }

    @Nested
    @DisplayName("Coût d'entretien annuel du matériel")
    class CoutEntretienMateriel {

        @Test
        @DisplayName("coutEntretien(annee) additionne pièces et main-d'œuvre des interventions de l'année uniquement")
        void materiel_coutEntretien_sommeAnneeDemandee() {
            Automoteur moi = moissonneuse();
            Salarie kevin = new Salarie("S03", "Faure", "Kévin", Poste.MECANICIEN_ATELIER);
            kevin.ajouterTauxHoraire(2025, new BigDecimal("26.00"));
            kevin.ajouterTauxHoraire(2026, new BigDecimal("28.00"));

            // 2025 : 2.0 h × 26.00 = 52.00 (ne doit pas compter en 2026)
            new Intervention("A-2025-001", moi, kevin, LocalDate.of(2025, 10, 10),
                    TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("2.0"));

            // 2026 #1 : 3.5 h × 28.00 = 98.00 + pièces (186.40 + 19.60 = 206.00) -> 304.00
            Intervention i1 = new Intervention("A-2026-087", moi, kevin, LocalDate.of(2026, 8, 16),
                    TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("3.5"));
            i1.utiliserPiece(new Piece("84455012", "Courroie", new BigDecimal("186.40"), 3), 1);
            i1.utiliserPiece(new Piece("GR-400", "Graisse", new BigDecimal("9.80"), 10), 2);

            // 2026 #2 : 1.0 h × 28.00 = 28.00 (sans pièce) -> 28.00
            new Intervention("A-2026-099", moi, kevin, LocalDate.of(2026, 11, 2),
                    TypeIntervention.REPARATION_PANNE, new BigDecimal("1.0"));

            assertThat(moi.coutEntretien(2026)).isEqualByComparingTo("332.00");
            assertThat(moi.coutEntretien(2025)).isEqualByComparingTo("52.00");
            assertThat(moi.coutEntretien(2024)).isEqualByComparingTo("0.00");
        }
    }

    @Nested
    @DisplayName("Identité")
    class Identite {

        @Test
        @DisplayName("deux utilisations de même couple (intervention, pièce) sont égales")
        void equals_memeCouple_egales() {
            Intervention fiche = interventionEn(moissonneuse(), mecanicienAvecTaux(2026, "28.00"),
                    LocalDate.of(2026, 8, 16), "A-2026-087");
            Piece courroie = new Piece("84455012", "Courroie", new BigDecimal("186.40"), 5);
            UtilisationPiece a = new UtilisationPiece(fiche, courroie, 1, new BigDecimal("186.40"));
            UtilisationPiece b = new UtilisationPiece(fiche, courroie, 2, new BigDecimal("186.40"));

            assertThat(a).isEqualTo(b);
            assertThat(a.hashCode()).isEqualTo(b.hashCode());
            assertThat(new UtilisationPiece.Identifiant("A-2026-087", "84455012"))
                    .isEqualTo(new UtilisationPiece.Identifiant("A-2026-087", "84455012"));
        }
    }
}
