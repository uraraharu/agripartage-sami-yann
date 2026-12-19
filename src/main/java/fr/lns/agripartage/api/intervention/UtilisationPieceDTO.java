package fr.lns.agripartage.api.intervention;

import java.math.BigDecimal;

/**
 * Représentation d'une pièce utilisée lors d'une intervention, échangée par l'API.
 * <p>
 * {@code libellePiece}, {@code prixUnitaireApplique} (copié depuis le catalogue et figé au jour de
 * l'intervention, RG43) et {@code sousTotal} sont calculés par le serveur : renseignés en sortie,
 * ignorés en entrée.
 */
public record UtilisationPieceDTO(
        String refFournisseur,
        String libellePiece,
        Integer quantiteUtilisee,
        BigDecimal prixUnitaireApplique,
        BigDecimal sousTotal) {

    public static UtilisationPieceDTO depuis(UtilisationPiece utilisation) {
        return new UtilisationPieceDTO(
                utilisation.getPiece().getRefFournisseur(),
                utilisation.getPiece().getLibelle(),
                utilisation.getQuantiteUtilisee(),
                utilisation.getPrixUnitaireApplique(),
                utilisation.sousTotal());
    }
}
