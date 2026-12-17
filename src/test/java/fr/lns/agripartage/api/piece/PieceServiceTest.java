package fr.lns.agripartage.api.piece;

import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PieceServiceTest {

    private static final String REF = "84455012";
    private static final String LIBELLE = "Courroie d'entraînement";
    private static final BigDecimal PRIX = new BigDecimal("186.40");

    @Mock
    private PieceRepository repository;

    @InjectMocks
    private PieceService service;

    private static Piece piece() {
        return new Piece(REF, LIBELLE, PRIX, 5);
    }

    @Test
    @DisplayName("lister trie les pièces par libellé")
    void lister_trieParLibelle() {
        when(repository.findAll(Sort.by("libelle"))).thenReturn(List.of(piece()));

        assertThat(service.lister()).containsExactly(piece());
    }

    @Nested
    @DisplayName("Recherche")
    class Recherche {

        @Test
        @DisplayName("trouver renvoie la pièce existante")
        void trouver_refExistante_renvoiePiece() {
            when(repository.findById(REF)).thenReturn(Optional.of(piece()));

            assertThat(service.trouver(REF).getRefFournisseur()).isEqualTo(REF);
        }

        @Test
        @DisplayName("trouver lève une exception si la référence est inconnue")
        void trouver_refInconnue_leveException() {
            when(repository.findById(REF)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.trouver(REF))
                    .isInstanceOf(RessourceIntrouvableException.class)
                    .hasMessage("Aucune pièce avec la référence " + REF);
        }
    }

    @Nested
    @DisplayName("Création")
    class Creation {

        private final PieceDTO donnees = new PieceDTO(REF, LIBELLE, PRIX, 5);

        @Test
        @DisplayName("une pièce nouvelle est enregistrée")
        void creer_refLibre_enregistre() {
            when(repository.existsById(REF)).thenReturn(false);
            when(repository.save(any(Piece.class))).thenAnswer(invocation -> invocation.getArgument(0));

            Piece creee = service.creer(donnees);

            assertThat(creee.getRefFournisseur()).isEqualTo(REF);
            assertThat(creee.getLibelle()).isEqualTo(LIBELLE);
            assertThat(creee.getPrixUnitaire()).isEqualByComparingTo(PRIX);
            assertThat(creee.getQuantiteStock()).isEqualTo(5);
            verify(repository).save(creee);
        }

        @Test
        @DisplayName("une référence déjà utilisée est refusée")
        void creer_refExistante_leveException() {
            when(repository.existsById(REF)).thenReturn(true);

            assertThatThrownBy(() -> service.creer(donnees))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Une pièce avec la référence " + REF + " existe déjà");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("une quantité en stock absente est refusée sans accès à la base")
        void creer_stockNull_leveException() {
            PieceDTO sansStock = new PieceDTO(REF, LIBELLE, PRIX, null);

            assertThatThrownBy(() -> service.creer(sansStock))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité en stock est obligatoire");
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("des données invalides sont refusées par l'entité sans accès à la base")
        void creer_donneesInvalides_leveException() {
            PieceDTO invalide = new PieceDTO(REF, LIBELLE, new BigDecimal("-1.00"), 5);

            assertThatThrownBy(() -> service.creer(invalide))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Le prix unitaire de la pièce ne peut pas être négatif");
            verify(repository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Modification, réapprovisionnement et suppression")
    class ModificationSuppression {

        @Test
        @DisplayName("modifier met à jour le libellé, le prix unitaire et le stock")
        void modifier_donneesValides_metAJour() {
            when(repository.findById(REF)).thenReturn(Optional.of(piece()));

            Piece modifiee = service.modifier(REF,
                    new PieceDTO(null, "Courroie renforcée", new BigDecimal("195.00"), 12));

            assertThat(modifiee.getLibelle()).isEqualTo("Courroie renforcée");
            assertThat(modifiee.getPrixUnitaire()).isEqualByComparingTo("195.00");
            assertThat(modifiee.getQuantiteStock()).isEqualTo(12);
        }

        @Test
        @DisplayName("modifier avec un stock négatif est refusé et ne modifie rien (RG44)")
        void modifier_stockNegatif_leveExceptionEtLaisseInchange() {
            Piece existante = piece();
            when(repository.findById(REF)).thenReturn(Optional.of(existante));

            assertThatThrownBy(() -> service.modifier(REF,
                    new PieceDTO(REF, "Autre libellé", new BigDecimal("10.00"), -1)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité en stock ne peut pas être négative (RG44)");
            assertThat(existante.getLibelle()).isEqualTo(LIBELLE);
            assertThat(existante.getPrixUnitaire()).isEqualByComparingTo(PRIX);
            assertThat(existante.getQuantiteStock()).isEqualTo(5);
        }

        @Test
        @DisplayName("modifier avec un stock absent est refusé")
        void modifier_stockNull_leveException() {
            when(repository.findById(REF)).thenReturn(Optional.of(piece()));

            assertThatThrownBy(() -> service.modifier(REF,
                    new PieceDTO(REF, LIBELLE, PRIX, null)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité en stock est obligatoire");
        }

        @Test
        @DisplayName("modifier avec une référence dans le corps différente de l'URL est refusé")
        void modifier_refIncoherente_leveException() {
            assertThatThrownBy(() -> service.modifier(REF,
                    new PieceDTO("GR-400", LIBELLE, PRIX, 5)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La référence fournisseur du corps (GR-400) ne correspond pas à celui de l'URL (" + REF + ")");
            verify(repository, never()).findById(any());
        }

        @Test
        @DisplayName("reapprovisionner augmente le stock de la pièce")
        void reapprovisionner_quantiteValide_augmenteStock() {
            when(repository.findById(REF)).thenReturn(Optional.of(piece()));

            Piece resultat = service.reapprovisionner(REF, 4);

            assertThat(resultat.getQuantiteStock()).isEqualTo(9);
        }

        @Test
        @DisplayName("reapprovisionner refuse une quantité absente ou non positive")
        void reapprovisionner_quantiteAbsente_leveException() {
            assertThatThrownBy(() -> service.reapprovisionner(REF, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("La quantité réapprovisionnée est obligatoire");
            verify(repository, never()).findById(any());
        }

        @Test
        @DisplayName("supprimer supprime la pièce trouvée")
        void supprimer_refExistante_supprime() {
            Piece existante = piece();
            when(repository.findById(REF)).thenReturn(Optional.of(existante));

            service.supprimer(REF);

            verify(repository).delete(existante);
        }

        @Test
        @DisplayName("supprimer une référence inconnue lève une exception")
        void supprimer_refInconnue_leveException() {
            when(repository.findById(REF)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.supprimer(REF)).isInstanceOf(RessourceIntrouvableException.class);
            verify(repository, never()).delete(any());
        }
    }
}
