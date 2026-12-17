package fr.lns.agripartage.api.piece;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PieceTest {

    private static final String REF_COURROIE = "84455012";
    private static final String LIBELLE_COURROIE = "Courroie d'entraînement";
    private static final BigDecimal PRIX_COURROIE = new BigDecimal("186.40");

    private static Piece pieceValide() {
        return new Piece(REF_COURROIE, LIBELLE_COURROIE, PRIX_COURROIE, 5);
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("une pièce valide conserve toutes ses données et normalise le prix à 2 décimales")
        void creation_donneesValides_attributsRenseignes() {
            Piece piece = new Piece("GR-400", "Cartouche de graisse", new BigDecimal("9.8"), 12);

            assertThat(piece.getRefFournisseur()).isEqualTo("GR-400");
            assertThat(piece.getLibelle()).isEqualTo("Cartouche de graisse");
            assertThat(piece.getPrixUnitaire()).isEqualByComparingTo("9.80");
            assertThat(piece.getPrixUnitaire().scale()).isEqualTo(2);
            assertThat(piece.getQuantiteStock()).isEqualTo(12);
        }

        @Test
        @DisplayName("les espaces autour de la référence et du libellé sont retirés")
        void creation_espacesSuperflus_nettoyes() {
            Piece piece = new Piece("  GR-400  ", "  Cartouche de graisse  ", new BigDecimal("9.80"), 0);

            assertThat(piece.getRefFournisseur()).isEqualTo("GR-400");
            assertThat(piece.getLibelle()).isEqualTo("Cartouche de graisse");
            assertThat(piece.getQuantiteStock()).isZero();
        }
    }

    @Nested
    @DisplayName("Référence fournisseur")
    class RefFournisseur {

        @ParameterizedTest(name = "référence refusée : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\t"})
        void creation_refAbsente_leveException(String ref) {
            assertThatThrownBy(() -> new Piece(ref, LIBELLE_COURROIE, PRIX_COURROIE, 1))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La référence fournisseur est obligatoire");
        }

        @Test
        @DisplayName("30 caractères sont acceptés")
        void creation_30Caracteres_acceptee() {
            String ref = "R".repeat(30);
            Piece piece = new Piece(ref, LIBELLE_COURROIE, PRIX_COURROIE, 1);

            assertThat(piece.getRefFournisseur()).isEqualTo(ref);
        }

        @Test
        @DisplayName("31 caractères sont refusés")
        void creation_31Caracteres_leveException() {
            assertThatThrownBy(() -> new Piece("R".repeat(31), LIBELLE_COURROIE, PRIX_COURROIE, 1))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La référence fournisseur ne doit pas dépasser 30 caractères");
        }
    }

    @Nested
    @DisplayName("Libellé")
    class Libelle {

        @ParameterizedTest(name = "libellé refusé : \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\n"})
        void setLibelle_absent_leveException(String libelle) {
            Piece piece = pieceValide();

            assertThatThrownBy(() -> piece.setLibelle(libelle))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le libellé de la pièce est obligatoire");
            assertThat(piece.getLibelle()).isEqualTo(LIBELLE_COURROIE);
        }

        @Test
        @DisplayName("100 caractères sont acceptés")
        void setLibelle_100Caracteres_accepte() {
            Piece piece = pieceValide();
            String libelle = "P".repeat(100);

            piece.setLibelle(libelle);

            assertThat(piece.getLibelle()).isEqualTo(libelle);
        }

        @Test
        @DisplayName("101 caractères sont refusés")
        void setLibelle_101Caracteres_leveException() {
            Piece piece = pieceValide();

            assertThatThrownBy(() -> piece.setLibelle("P".repeat(101)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le libellé de la pièce ne doit pas dépasser 100 caractères");
            assertThat(piece.getLibelle()).isEqualTo(LIBELLE_COURROIE);
        }
    }

    @Nested
    @DisplayName("Prix unitaire")
    class PrixUnitaire {

        @Test
        @DisplayName("un prix nul (null) est refusé")
        void setPrixUnitaire_null_leveException() {
            Piece piece = pieceValide();

            assertThatThrownBy(() -> piece.setPrixUnitaire(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prix unitaire de la pièce est obligatoire");
            assertThat(piece.getPrixUnitaire()).isEqualByComparingTo(PRIX_COURROIE);
        }

        @Test
        @DisplayName("un prix à zéro est accepté")
        void setPrixUnitaire_zero_accepte() {
            Piece piece = pieceValide();

            piece.setPrixUnitaire(BigDecimal.ZERO);

            assertThat(piece.getPrixUnitaire()).isEqualByComparingTo("0.00");
        }

        @Test
        @DisplayName("un prix négatif est refusé et laisse l'ancien prix inchangé")
        void setPrixUnitaire_negatif_leveException() {
            Piece piece = pieceValide();

            assertThatThrownBy(() -> piece.setPrixUnitaire(new BigDecimal("-0.01")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prix unitaire de la pièce ne peut pas être négatif");
            assertThat(piece.getPrixUnitaire()).isEqualByComparingTo(PRIX_COURROIE);
        }

        @Test
        @DisplayName("plus de deux décimales significatives est refusé")
        void setPrixUnitaire_troisDecimales_leveException() {
            Piece piece = pieceValide();

            assertThatThrownBy(() -> piece.setPrixUnitaire(new BigDecimal("12.345")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prix unitaire de la pièce ne doit pas comporter plus de 2 décimales");
            assertThat(piece.getPrixUnitaire()).isEqualByComparingTo(PRIX_COURROIE);
        }

        @Test
        @DisplayName("le plafond DECIMAL(8,2) est accepté et son dépassement refusé")
        void setPrixUnitaire_plafond() {
            Piece piece = pieceValide();

            piece.setPrixUnitaire(new BigDecimal("999999.99"));
            assertThat(piece.getPrixUnitaire()).isEqualByComparingTo("999999.99");

            assertThatThrownBy(() -> piece.setPrixUnitaire(new BigDecimal("1000000.00")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prix unitaire de la pièce ne doit pas dépasser 999999.99");
            assertThat(piece.getPrixUnitaire()).isEqualByComparingTo("999999.99");
        }
    }

    @Nested
    @DisplayName("Stock (RG44)")
    class Stock {

        @ParameterizedTest(name = "stock négatif refusé : {0}")
        @ValueSource(ints = {-1, Integer.MIN_VALUE})
        void setQuantiteStock_negatif_leveException(int stock) {
            Piece piece = pieceValide();

            assertThatThrownBy(() -> piece.setQuantiteStock(stock))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité en stock ne peut pas être négative (RG44)");
            assertThat(piece.getQuantiteStock()).isEqualTo(5);
        }

        @Test
        @DisplayName("preleverStock déduit la quantité et accepte de tomber exactement à zéro")
        void preleverStock_quantiteValide_diminueStock() {
            Piece piece = pieceValide();

            piece.preleverStock(2);
            assertThat(piece.getQuantiteStock()).isEqualTo(3);

            piece.preleverStock(3);
            assertThat(piece.getQuantiteStock()).isZero();
        }

        @ParameterizedTest(name = "prélèvement invalide : {0}")
        @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
        void preleverStock_nonPositif_leveException(int quantite) {
            Piece piece = pieceValide();

            assertThatThrownBy(() -> piece.preleverStock(quantite))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité prélevée doit être strictement positive");
            assertThat(piece.getQuantiteStock()).isEqualTo(5);
        }

        @Test
        @DisplayName("preleverStock refuse un prélèvement supérieur au stock disponible sans modifier le stock (RG44)")
        void preleverStock_stockInsuffisant_leveException() {
            Piece piece = pieceValide();

            assertThatThrownBy(() -> piece.preleverStock(6))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Stock insuffisant pour la pièce 84455012 : demandé 6, disponible 5 (RG44)");
            assertThat(piece.getQuantiteStock()).isEqualTo(5);
        }

        @Test
        @DisplayName("reapprovisionner augmente le stock et refuse une quantité non positive")
        void reapprovisionner_casNominauxEtLimites() {
            Piece piece = pieceValide();

            piece.reapprovisionner(4);
            assertThat(piece.getQuantiteStock()).isEqualTo(9);

            assertThatThrownBy(() -> piece.reapprovisionner(0))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité réapprovisionnée doit être strictement positive");
            assertThat(piece.getQuantiteStock()).isEqualTo(9);

            assertThatThrownBy(() -> piece.reapprovisionner(Integer.MAX_VALUE))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité en stock dépasse la capacité maximale");
            assertThat(piece.getQuantiteStock()).isEqualTo(9);
        }

        @Test
        @DisplayName("mettreAJour refuse tout changement partiel si un champ est invalide")
        void mettreAJour_champInvalide_aucunChangement() {
            Piece piece = pieceValide();

            assertThatThrownBy(() -> piece.mettreAJour("Nouveau libellé", new BigDecimal("10.00"), -1))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité en stock ne peut pas être négative (RG44)");

            assertThat(piece.getLibelle()).isEqualTo(LIBELLE_COURROIE);
            assertThat(piece.getPrixUnitaire()).isEqualByComparingTo(PRIX_COURROIE);
            assertThat(piece.getQuantiteStock()).isEqualTo(5);
        }
    }

    @Nested
    @DisplayName("Identité")
    class Identite {

        @Test
        @DisplayName("deux pièces de même référence fournisseur sont égales")
        void equals_memeRef_egales() {
            Piece a = pieceValide();
            Piece b = new Piece(REF_COURROIE, "Autre libellé", BigDecimal.TEN, 1);

            assertThat(a).isEqualTo(b);
            assertThat(a.hashCode()).isEqualTo(b.hashCode());
        }

        @Test
        @DisplayName("deux pièces de références différentes ne sont pas égales")
        void equals_refDifferente_differentes() {
            Piece a = pieceValide();
            Piece b = new Piece("GR-400", LIBELLE_COURROIE, PRIX_COURROIE, 5);

            assertThat(a).isNotEqualTo(b);
        }

        @Test
        @DisplayName("une pièce n'est égale ni à null ni à un autre type")
        void equals_nullOuAutreType_faux() {
            Piece piece = pieceValide();

            assertThat(piece).isNotEqualTo(null);
            assertThat(piece).isNotEqualTo(REF_COURROIE);
            assertThat(piece).isEqualTo(piece);
        }

        @Test
        @DisplayName("toString affiche la référence, le libellé, le prix et le stock")
        void toString_contientChampsPrincipaux() {
            assertThat(pieceValide().toString())
                    .isEqualTo("Piece{refFournisseur='84455012', libelle='Courroie d'entraînement', prixUnitaire=186.40, quantiteStock=5}");
        }
    }
}
