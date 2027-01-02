package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.api.compte.Role;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Formulaire de création d'un compte. Le titulaire est choisi dans une seule liste ({@code personne:3} ou
 * {@code salarie:S02}) : il ne peut donc pas être à la fois une personne et un salarié.
 */
public class FormulaireCompte {

    static final String PREFIXE_PERSONNE = "personne:";
    static final String PREFIXE_SALARIE = "salarie:";
    private static final Pattern PERSONNE = Pattern.compile(PREFIXE_PERSONNE + "(\\d{1,9})");
    private static final Pattern SALARIE = Pattern.compile(PREFIXE_SALARIE + "(.+)");

    private String titulaire;
    private Role role;
    private String motDePasse;

    /** Un titulaire absent ou illisible n'est pas envoyé : l'API refuse alors la création avec son message. */
    public CreationCompte versCreation() {
        String idPersonne = extraire(PERSONNE);
        return new CreationCompte(motDePasse,
                idPersonne == null ? null : Integer.valueOf(idPersonne), extraire(SALARIE), role);
    }

    private String extraire(Pattern format) {
        Matcher valeur = format.matcher(titulaire == null ? "" : titulaire);
        return valeur.matches() ? valeur.group(1) : null;
    }

    public String getTitulaire() {
        return titulaire;
    }

    public void setTitulaire(String titulaire) {
        this.titulaire = titulaire;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }
}
