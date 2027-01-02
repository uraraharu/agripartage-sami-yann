package fr.lns.agripartage.api.compte;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Compte échangé par l'API.
 *
 * @param id               généré par la base, ignoré en création
 * @param identifiant      généré en création ({@code prenom.nom}, avec un chiffre pour un homonyme), ignoré en entrée
 * @param motDePasse       en clair, reçu en création seulement ; jamais renvoyé
 * @param idPersonne       titulaire, si le compte est celui d'une personne
 * @param matriculeSalarie titulaire, si le compte est celui d'un salarié
 * @param role             rôle du compte (par défaut ADHERENT pour une personne, MECANICIEN pour un salarié)
 * @param motDePasseProvisoire vrai si le titulaire doit encore changer le mot de passe ; calculé, ignoré en entrée
 */
public record CompteDTO(
        Integer id,
        String identifiant,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String motDePasse,
        Integer idPersonne,
        String matriculeSalarie,
        Role role,
        boolean motDePasseProvisoire) {

    public CompteDTO(Integer id, String identifiant, String motDePasse, Integer idPersonne, String matriculeSalarie,
                     Role role) {
        this(id, identifiant, motDePasse, idPersonne, matriculeSalarie, role, false);
    }

    public CompteDTO(Integer id, String identifiant, String motDePasse, Integer idPersonne, String matriculeSalarie) {
        this(id, identifiant, motDePasse, idPersonne, matriculeSalarie, null);
    }

    public static CompteDTO depuis(Compte compte) {
        return new CompteDTO(compte.getId(), compte.getIdentifiant(), null,
                compte.getPersonne() == null ? null : compte.getPersonne().getId(),
                compte.getSalarie() == null ? null : compte.getSalarie().getMatricule(),
                compte.getRole(),
                compte.isMotDePasseProvisoire());
    }

    /** Sans le mot de passe, pour qu'il n'arrive jamais dans un journal. */
    @Override
    public String toString() {
        return "CompteDTO[id=" + id + ", identifiant=" + identifiant + ", idPersonne=" + idPersonne
                + ", matriculeSalarie=" + matriculeSalarie + ", role=" + role + "]";
    }
}
