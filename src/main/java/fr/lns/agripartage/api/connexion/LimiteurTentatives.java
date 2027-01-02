package fr.lns.agripartage.api.connexion;

import fr.lns.agripartage.api.commun.TropDeTentativesException;
import fr.lns.agripartage.api.compte.Compte;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limite les essais de connexion en mémoire (S4) : après 5 échecs pour un même couple (identifiant, adresse IP),
 * l'accès est bloqué pendant 15 minutes.
 * <p>
 * Le compteur est porté par le couple identifiant + IP (et non par identifiant seul) afin qu'un tiers ne puisse pas
 * verrouiller le compte d'un autre utilisateur. Il repart à zéro au redémarrage de l'application.
 */
@Component
public class LimiteurTentatives {

    static final int MAX_ECHECS = 5;
    static final Duration DUREE_BLOCAGE = Duration.ofMinutes(15);
    static final int MAX_ENTREES = 10_000;
    static final String MESSAGE_BLOQUE = "Trop de tentatives de connexion. Réessayez dans 15 minutes.";

    private final Clock horloge;
    private final ConcurrentHashMap<Cle, Etat> tentatives = new ConcurrentHashMap<>();

    public LimiteurTentatives(Clock horloge) {
        this.horloge = Objects.requireNonNull(horloge, "L'horloge est obligatoire");
    }

    /** Refuse la tentative si le couple (identifiant, adresse IP) est actuellement bloqué. */
    public void verifierNonBloque(String identifiant, String adresseIp) {
        Cle cle = cleDe(identifiant, adresseIp);
        Instant maintenant = horloge.instant();
        Etat etat = tentatives.get(cle);
        if (etat == null || etat.bloqueJusqua() == null) {
            return;
        }
        if (maintenant.isBefore(etat.bloqueJusqua())) {
            long reste = Duration.between(maintenant, etat.bloqueJusqua()).getSeconds();
            throw new TropDeTentativesException(MESSAGE_BLOQUE, Math.max(1L, reste));
        }
        tentatives.remove(cle, etat);
    }

    /** Enregistre un échec et active le blocage dès le 5e échec consécutif. */
    public void enregistrerEchec(String identifiant, String adresseIp) {
        Instant maintenant = horloge.instant();
        if (tentatives.size() >= MAX_ENTREES) {
            purger(maintenant);
        }
        Cle cle = cleDe(identifiant, adresseIp);
        tentatives.compute(cle, (k, actuel) -> {
            int echecs = 1;
            if (actuel != null && !estExpire(actuel, maintenant)) {
                echecs = actuel.echecs() + 1;
            }
            Instant blocage = echecs >= MAX_ECHECS ? maintenant.plus(DUREE_BLOCAGE) : null;
            return new Etat(echecs, blocage, maintenant);
        });
    }

    /** Efface le compteur après une connexion réussie. */
    public void reinitialiser(String identifiant, String adresseIp) {
        tentatives.remove(cleDe(identifiant, adresseIp));
    }

    private void purger(Instant maintenant) {
        tentatives.entrySet().removeIf(entree -> estExpire(entree.getValue(), maintenant));
    }

    private static boolean estExpire(Etat etat, Instant maintenant) {
        if (etat.bloqueJusqua() != null) {
            return !maintenant.isBefore(etat.bloqueJusqua());
        }
        return !maintenant.isBefore(etat.derniereActivite().plus(DUREE_BLOCAGE));
    }

    private static Cle cleDe(String identifiant, String adresseIp) {
        String id = Compte.normaliser(identifiant);
        String ip = adresseIp == null ? "" : adresseIp.strip();
        return new Cle(id, ip);
    }

    private record Cle(String identifiant, String adresseIp) {
    }

    private record Etat(int echecs, Instant bloqueJusqua, Instant derniereActivite) {
    }
}
