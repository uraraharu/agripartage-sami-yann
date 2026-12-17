package fr.lns.agripartage.api.piece;

import java.math.BigDecimal;

/**
 * Représentation d'une pièce échangée par l'API, en entrée comme en sortie.
 * Aucune validation ici : c'est {@link Piece} qui contrôle les données.
 * En modification, la référence fournisseur de l'URL fait foi.
 */
public record PieceDTO(
        String refFournisseur,
        String libelle,
        BigDecimal prixUnitaire,
        Integer quantiteStock) {

    public static PieceDTO depuis(Piece piece) {
        return new PieceDTO(
                piece.getRefFournisseur(),
                piece.getLibelle(),
                piece.getPrixUnitaire(),
                piece.getQuantiteStock());
    }
}
