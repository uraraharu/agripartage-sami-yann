package fr.lns.agripartage.web.atelier;

import fr.lns.agripartage.api.intervention.UtilisationPieceDTO;

/** Données saisies pour associer une pièce du stock à une intervention. */
public class FormulaireUtilisationPiece {

    private String refFournisseur;
    private Integer quantiteUtilisee;

    /** Convertit le formulaire en DTO pour l'API. */
    public UtilisationPieceDTO versDto() {
        String ref = refFournisseur != null && !refFournisseur.isBlank() ? refFournisseur.trim() : null;
        return new UtilisationPieceDTO(ref, null, quantiteUtilisee, null, null);
    }

    public String getRefFournisseur() { return refFournisseur; }
    public void setRefFournisseur(String refFournisseur) { this.refFournisseur = refFournisseur; }
    public Integer getQuantiteUtilisee() { return quantiteUtilisee; }
    public void setQuantiteUtilisee(Integer quantiteUtilisee) { this.quantiteUtilisee = quantiteUtilisee; }
}
