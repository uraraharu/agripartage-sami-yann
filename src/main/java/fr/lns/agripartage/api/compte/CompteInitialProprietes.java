package fr.lns.agripartage.api.compte;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propriétés {@code agripartage.compte-initial.*} : compte d'administration créé au premier démarrage.
 *
 * @param identifiant identifiant de connexion
 * @param motDePasse  mot de passe en clair, lu dans l'environnement ; vide = pas de création
 */
@ConfigurationProperties(prefix = "agripartage.compte-initial")
public record CompteInitialProprietes(String identifiant, String motDePasse) {

    public boolean estRenseigne() {
        return motDePasse != null && !motDePasse.isBlank();
    }

    @Override
    public String toString() {
        return "CompteInitialProprietes[identifiant=" + identifiant + "]";
    }
}
