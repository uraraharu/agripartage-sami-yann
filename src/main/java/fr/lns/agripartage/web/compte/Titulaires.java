package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.api.compte.CompteDTO;
import fr.lns.agripartage.api.personne.PersonneDTO;
import fr.lns.agripartage.api.salarie.SalarieDTO;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Titulaires possibles d'un compte : leur nom à l'affichage, et ceux qui n'ont pas encore de compte. */
record Titulaires(List<PersonneDTO> personnes, List<SalarieDTO> salaries) {

    /** Option de la liste déroulante du formulaire. */
    public record Choix(String valeur, String libelle) {
    }

    String nomDe(CompteDTO compte) {
        if (compte.idPersonne() != null) {
            return personnes.stream().filter(p -> compte.idPersonne().equals(p.id())).findFirst()
                    .map(p -> p.prenom() + " " + p.nom() + " (adhérent)")
                    .orElse("Personne n° " + compte.idPersonne());
        }
        if (compte.matriculeSalarie() != null) {
            return salaries.stream().filter(s -> compte.matriculeSalarie().equals(s.matricule())).findFirst()
                    .map(s -> s.prenom() + " " + s.nom() + " (salarié " + s.matricule() + ")")
                    .orElse("Salarié " + compte.matriculeSalarie());
        }
        return "Aucun (administration)";
    }

    List<Choix> personnesSansCompte(List<CompteDTO> comptes) {
        Set<Integer> prises = comptes.stream().map(CompteDTO::idPersonne)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        return personnes.stream().filter(p -> !prises.contains(p.id()))
                .map(p -> new Choix(FormulaireCompte.PREFIXE_PERSONNE + p.id(), p.prenom() + " " + p.nom()))
                .toList();
    }

    List<Choix> salariesSansCompte(List<CompteDTO> comptes) {
        Set<String> pris = comptes.stream().map(CompteDTO::matriculeSalarie)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        return salaries.stream().filter(s -> !pris.contains(s.matricule()))
                .map(s -> new Choix(FormulaireCompte.PREFIXE_SALARIE + s.matricule(),
                        s.prenom() + " " + s.nom() + " (" + s.matricule() + ")"))
                .toList();
    }
}
