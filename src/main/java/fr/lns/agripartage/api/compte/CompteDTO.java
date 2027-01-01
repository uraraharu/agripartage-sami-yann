package fr.lns.agripartage.api.compte;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Compte échangé par l'API.
 *
 * @param id               généré par la base, ignoré en création
 * @param motDePasse       en clair, reçu en création seulement ; jamais renvoyé
 * @param idPersonne       titulaire, si le compte est celui d'une personne
 * @param matriculeSalarie titulaire, si le compte est celui d'un salarié
 * @param role             rôle du compte (par défaut ADHERENT pour une personne, MECANICIEN pour un salarié)
 */
public record CompteDTO(
        Integer id,
        String identifiant,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String motDePasse,
        Integer idPersonne,
        String matriculeSalarie,
        Role role) {

    public CompteDTO(Integer id, String identifiant, String motDePasse, Integer idPersonne, String matriculeSalarie) {
        this(id, identifiant, motDePasse, idPersonne, matriculeSalarie, null);
    }

    public static CompteDTO depuis(Compte compte) {
        return new CompteDTO(compte.getId(), compte.getIdentifiant(), null,
                compte.getPersonne() == null ? null : compte.getPersonne().getId(),
                compte.getSalarie() == null ? null : compte.getSalarie().getMatricule(),
                compte.getRole());
    }

    /** Sans le mot de passe, pour qu'il n'arrive jamais dans un journal. */
    @Override
    public String toString() {
        return "CompteDTO[id=" + id + ", identifiant=" + identifiant + ", idPersonne=" + idPersonne
                + ", matriculeSalarie=" + matriculeSalarie + ", role=" + role + "]";
    }
}
