package fr.lns.agripartage.api.materiel;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Représentation d'un matériel échangée par l'API, en entrée comme en sortie.
 * <p>
 * Le type (RG9) est obligatoire à la création puis figé. Les champs propres à une famille ne concernent qu'elle :
 * {@code puissanceCh}, {@code compteurHoraire} et {@code immatriculation} pour un automoteur (RG10),
 * {@code largeurTravailM} et {@code puissanceMinCh} pour un outil attelé (RG11) ; ils valent null pour l'autre
 * famille, en sortie, et sont ignorés pour elle en entrée.
 * <p>
 * {@code etat} est renseigné en sortie et ignoré en entrée : un matériel est créé disponible (RG12) et son état
 * change par {@code PUT /api/materiels/{numInventaire}/etat}. En modification, le numéro d'inventaire de l'URL
 * fait foi. La catégorie et le responsable sont représentés par leur identifiant (RG8, RG14).
 */
public record MaterielDTO(
        String numInventaire,
        TypeMateriel type,
        String designation,
        String marque,
        String modele,
        LocalDate dateAchat,
        BigDecimal prixAchat,
        EtatMateriel etat,
        Integer idCategorie,
        Integer idResponsable,
        Integer puissanceCh,
        BigDecimal compteurHoraire,
        String immatriculation,
        BigDecimal largeurTravailM,
        Integer puissanceMinCh) {

    public static MaterielDTO depuis(Materiel materiel) {
        Automoteur automoteur = materiel instanceof Automoteur a ? a : null;
        OutilAttele outil = materiel instanceof OutilAttele o ? o : null;
        return new MaterielDTO(
                materiel.getNumInventaire(),
                TypeMateriel.de(materiel),
                materiel.getDesignation(),
                materiel.getMarque(),
                materiel.getModele(),
                materiel.getDateAchat(),
                materiel.getPrixAchat(),
                materiel.getEtat(),
                materiel.getCategorie().getId(),
                materiel.getResponsable().getId(),
                automoteur != null ? automoteur.getPuissanceCh() : null,
                automoteur != null ? automoteur.getCompteurHoraire() : null,
                automoteur != null ? automoteur.getImmatriculation() : null,
                outil != null ? outil.getLargeurTravailM() : null,
                outil != null ? outil.getPuissanceMinCh() : null);
    }
}
