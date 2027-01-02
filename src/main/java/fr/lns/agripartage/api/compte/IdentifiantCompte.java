package fr.lns.agripartage.api.compte;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Génère l'identifiant de connexion d'un titulaire : {@code prenom.nom}, suivi d'un chiffre pour un homonyme. */
final class IdentifiantCompte {

    /** Laisse la place du chiffre dans les 100 caractères de la colonne. */
    private static final int LONGUEUR_MAX_BASE = 90;
    private static final int PREMIER_CHIFFRE = 2;
    /** Pour un nom sans aucune lettre latine ni chiffre. */
    private static final String BASE_PAR_DEFAUT = "compte";

    private IdentifiantCompte() {
    }

    /** @param dejaPris vrai si l'identifiant est celui d'un compte existant */
    static String generer(String prenom, String nom, Predicate<String> dejaPris) {
        String base = base(prenom, nom);
        String identifiant = base;
        for (int chiffre = PREMIER_CHIFFRE; dejaPris.test(identifiant); chiffre++) {
            identifiant = base + chiffre;
        }
        return identifiant;
    }

    private static String base(String prenom, String nom) {
        String base = Stream.of(prenom, nom).map(IdentifiantCompte::simplifier)
                .filter(partie -> !partie.isEmpty())
                .collect(Collectors.joining("."));
        if (base.isEmpty()) {
            return BASE_PAR_DEFAUT;
        }
        return base.substring(0, Math.min(base.length(), LONGUEUR_MAX_BASE));
    }

    /** Minuscules sans accent ; toute suite d'autres caractères (espace, apostrophe…) devient un tiret. */
    private static String simplifier(String texte) {
        String minuscules = texte.toLowerCase(Locale.ROOT).replace("œ", "oe").replace("æ", "ae");
        return Normalizer.normalize(minuscules, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }
}
