package fr.lns.agripartage.api.personne;

/**
 * Représentation d'une personne échangée par l'API, en entrée comme en sortie.
 * L'identifiant est généré par la base : ignoré en création, pris dans l'URL en modification.
 * L'exploitation rattachée est représentée par son SIRET (RG4).
 */
public record PersonneDTO(
        Integer id,
        String nom,
        String prenom,
        String telPortable,
        String email,
        boolean estRepresentant,
        String siretExploitation) {

    public static PersonneDTO depuis(Personne personne) {
        return new PersonneDTO(
                personne.getId(),
                personne.getNom(),
                personne.getPrenom(),
                personne.getTelPortable(),
                personne.getEmail(),
                personne.isEstRepresentant(),
                personne.getExploitation().getSiret());
    }
}
