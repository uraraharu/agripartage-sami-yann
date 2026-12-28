package fr.lns.agripartage.api.categorie;

import java.math.BigDecimal;

/**
 * Représentation d'un tarif annuel d'une catégorie échangée par l'API, en entrée comme en sortie.
 * Aucune validation ici : c'est {@link Tarif} qui contrôle les valeurs (RG18).
 * En modification, l'année de l'URL fait foi ; seul le prix unitaire change.
 */
public record TarifDTO(Integer annee, BigDecimal prixUnitaire) {

    public static TarifDTO depuis(Tarif tarif) {
        return new TarifDTO(tarif.getAnnee(), tarif.getPrixUnitaire());
    }
}
