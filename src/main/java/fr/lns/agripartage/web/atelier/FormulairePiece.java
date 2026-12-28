package fr.lns.agripartage.web.atelier;

import fr.lns.agripartage.api.piece.PieceDTO;

import java.math.BigDecimal;

/** Données saisies dans le formulaire de création ou modification d'une pièce d'atelier. */
public class FormulairePiece {

    private String refFournisseur;
    private String libelle;
    private BigDecimal prixUnitaire;
    private Integer quantiteStock;

    /** Prépare un formulaire prérempli à partir d'un DTO retourné par l'API. */
    public static FormulairePiece depuis(PieceDTO dto) {
        FormulairePiece f = new FormulairePiece();
        f.setRefFournisseur(dto.refFournisseur());
        f.setLibelle(dto.libelle());
        f.setPrixUnitaire(dto.prixUnitaire());
        f.setQuantiteStock(dto.quantiteStock());
        return f;
    }

    /** Convertit le formulaire en DTO pour la création. */
    public PieceDTO versDto() {
        return versDto(refFournisseur);
    }

    /** Convertit le formulaire en DTO en imposant la référence de l'URL pour la modification. */
    public PieceDTO versDto(String refUrl) {
        String libelleNormalise = libelle != null && !libelle.isBlank() ? libelle.trim() : null;
        return new PieceDTO(refUrl, libelleNormalise, prixUnitaire, quantiteStock);
    }

    public String getRefFournisseur() { return refFournisseur; }
    public void setRefFournisseur(String refFournisseur) { this.refFournisseur = refFournisseur; }
    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public void setPrixUnitaire(BigDecimal prixUnitaire) { this.prixUnitaire = prixUnitaire; }
    public Integer getQuantiteStock() { return quantiteStock; }
    public void setQuantiteStock(Integer quantiteStock) { this.quantiteStock = quantiteStock; }
}
