package fr.lns.agripartage.api.securite;

import fr.lns.agripartage.api.bontravail.BonTravail;
import fr.lns.agripartage.api.commun.AccesRefuseException;
import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.facture.Facture;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneRepository;
import fr.lns.agripartage.api.reservation.Reservation;
import fr.lns.agripartage.web.commun.UtilisateurConnecte;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Règles d'accès métier (tâche S3) appliquées à l'utilisateur authentifié par jeton :
 * <ul>
 *   <li>un adhérent (ou responsable de matériel) est limité aux données de son exploitation ;</li>
 *   <li>seul le responsable du matériel (ou l'administrateur) confirme une réservation (RG24) ;</li>
 *   <li>seul le représentant d'une exploitation (ou la trésorière / l'administrateur) consulte ses factures (RG6).</li>
 * </ul>
 */
@Component
public class ControleAccesMetier {

    private final PersonneRepository personneRepository;

    public ControleAccesMetier(PersonneRepository personneRepository) {
        this.personneRepository = personneRepository;
    }

    /** Retourne l'identité applicative courante, ou vide si aucun utilisateur n'est authentifié (tests unitaires). */
    public Optional<ContexteUtilisateur> utilisateurCourant() {
        Authentication authentification = SecurityContextHolder.getContext().getAuthentication();
        if (authentification == null || !authentification.isAuthenticated()
                || authentification instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        Role role = extraireRole(authentification);
        if (role == null) {
            return Optional.empty();
        }
        Integer idPersonne = extraireIdPersonne(authentification);
        Personne personne = idPersonne == null ? null : personneRepository.findById(idPersonne).orElse(null);
        String siret = personne != null ? personne.getExploitation().getSiret() : null;
        boolean representant = personne != null && personne.isEstRepresentant();
        return Optional.of(new ContexteUtilisateur(role, idPersonne, siret, representant));
    }

    /** Indique si l'utilisateur courant peut voir cette exploitation dans les listes. */
    public boolean peutVoirExploitation(Exploitation exploitation) {
        if (exploitation == null) {
            return false;
        }
        Optional<ContexteUtilisateur> courant = utilisateurCourant();
        if (courant.isEmpty() || !courant.get().estRestreintExploitation()) {
            return true;
        }
        return courant.get().appartientA(exploitation.getSiret());
    }

    /** Vérifie que l'utilisateur peut consulter une exploitation (adhérent/responsable : la sienne uniquement). */
    public void verifierAccesExploitation(String siretCible) {
        utilisateurCourant().ifPresent(utilisateur -> {
            if (utilisateur.estRestreintExploitation()) {
                exigerMemeExploitation(utilisateur, siretCible);
            }
        });
    }

    /** Indique si l'utilisateur courant peut voir cette personne dans les listes. */
    public boolean peutVoirPersonne(Personne personne) {
        return personne != null && peutVoirExploitation(personne.getExploitation());
    }

    /** Vérifie que l'utilisateur peut consulter ou rattacher une personne à son exploitation. */
    public void verifierAccesPersonne(Personne personne) {
        if (personne == null) {
            return;
        }
        verifierAccesExploitation(personne.getExploitation().getSiret());
    }

    /** Indique si l'utilisateur courant peut voir une réservation dans les listes. */
    public boolean peutVoirReservation(Reservation reservation) {
        Optional<ContexteUtilisateur> courant = utilisateurCourant();
        if (courant.isEmpty() || !courant.get().estRestreintExploitation()) {
            return true;
        }
        ContexteUtilisateur utilisateur = courant.get();
        boolean memeExploitation = utilisateur.appartientA(reservation.getDemandeur().getExploitation().getSiret());
        boolean responsableMateriel = utilisateur.role() == Role.RESPONSABLE_MATERIEL
                && utilisateur.idPersonne() != null
                && utilisateur.idPersonne().equals(reservation.getMateriel().getResponsable().getId());
        return memeExploitation || responsableMateriel;
    }

    /** Vérifie que l'utilisateur peut consulter, modifier, annuler ou supprimer cette réservation. */
    public void verifierAccesReservation(Reservation reservation) {
        if (!peutVoirReservation(reservation)) {
            throw new AccesRefuseException("Vous ne pouvez consulter que les réservations de votre exploitation");
        }
    }

    /** Vérifie qu'un adhérent/responsable ne crée une réservation que pour un membre de son exploitation. */
    public void verifierCreationReservation(Personne demandeur) {
        verifierAccesExploitation(demandeur.getExploitation().getSiret());
    }

    /** RG24 : seul le responsable du matériel (ou l'administrateur) confirme une réservation. */
    public Integer resoudreEtVerifierConfirmateur(Reservation reservation, Integer idConfirmateur) {
        Optional<ContexteUtilisateur> courant = utilisateurCourant();
        if (courant.isEmpty()) {
            return idConfirmateur;
        }
        ContexteUtilisateur utilisateur = courant.get();
        if (utilisateur.role() == Role.ADMINISTRATEUR) {
            return idConfirmateur;
        }
        if (utilisateur.role() != Role.RESPONSABLE_MATERIEL || utilisateur.idPersonne() == null) {
            throw new AccesRefuseException("Seul le responsable du matériel peut confirmer une réservation (RG24)");
        }
        if (idConfirmateur != null && !utilisateur.idPersonne().equals(idConfirmateur)) {
            throw new AccesRefuseException(
                    "Vous ne pouvez pas confirmer une réservation au nom d'une autre personne (RG24)");
        }
        if (!utilisateur.idPersonne().equals(reservation.getMateriel().getResponsable().getId())) {
            throw new AccesRefuseException(
                    "Seul le responsable de ce matériel peut confirmer cette réservation (RG24)");
        }
        return utilisateur.idPersonne();
    }

    /** Indique si l'utilisateur courant peut voir un bon de travail dans les listes. */
    public boolean peutVoirBonTravail(BonTravail bon) {
        Optional<ContexteUtilisateur> courant = utilisateurCourant();
        if (courant.isEmpty() || !courant.get().estRestreintExploitation()) {
            return true;
        }
        ContexteUtilisateur utilisateur = courant.get();
        boolean memeExploitation = utilisateur.appartientA(bon.getRedacteur().getExploitation().getSiret());
        boolean responsableMateriel = utilisateur.role() == Role.RESPONSABLE_MATERIEL
                && utilisateur.idPersonne() != null
                && utilisateur.idPersonne().equals(bon.getMateriel().getResponsable().getId());
        return memeExploitation || responsableMateriel;
    }

    /** Vérifie que l'utilisateur peut consulter ou modifier ce bon de travail. */
    public void verifierAccesBonTravail(BonTravail bon) {
        if (!peutVoirBonTravail(bon)) {
            throw new AccesRefuseException("Vous ne pouvez consulter que les bons de travail de votre exploitation");
        }
    }

    /** Vérifie qu'un adhérent/responsable ne crée un bon de travail que pour son exploitation. */
    public void verifierCreationBonTravail(Personne redacteur) {
        verifierAccesExploitation(redacteur.getExploitation().getSiret());
    }

    /** RG6 : dans les listes, un adhérent/responsable ne voit les factures de son exploitation que s'il la représente. */
    public boolean peutVoirFacture(Facture facture) {
        Optional<ContexteUtilisateur> courant = utilisateurCourant();
        if (courant.isEmpty() || !courant.get().estRestreintExploitation()) {
            return true;
        }
        ContexteUtilisateur utilisateur = courant.get();
        return utilisateur.representant() && utilisateur.appartientA(facture.getExploitation().getSiret());
    }

    /** RG6 : vérifie le droit d'accès direct à une facture ou aux factures d'une exploitation. */
    public void verifierAccesFactureExploitation(String siretExploitation) {
        utilisateurCourant().ifPresent(utilisateur -> {
            if (!utilisateur.estRestreintExploitation()) {
                return;
            }
            exigerMemeExploitation(utilisateur, siretExploitation);
            if (!utilisateur.representant()) {
                throw new AccesRefuseException(
                        "Seul le représentant de l'exploitation peut consulter ses factures (RG6)");
            }
        });
    }

    private static void exigerMemeExploitation(ContexteUtilisateur utilisateur, String siretCible) {
        if (!utilisateur.appartientA(siretCible)) {
            throw new AccesRefuseException("Accès refusé aux données d'une autre exploitation");
        }
    }

    private static Role extraireRole(Authentication authentification) {
        for (GrantedAuthority autorite : authentification.getAuthorities()) {
            String valeur = autorite.getAuthority();
            if (valeur != null && valeur.startsWith("ROLE_")) {
                try {
                    return Role.valueOf(valeur.substring("ROLE_".length()));
                } catch (IllegalArgumentException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static Integer extraireIdPersonne(Authentication authentification) {
        Object principal = authentification.getPrincipal();
        if (principal instanceof Jwt jeton) {
            Object valeur = jeton.getClaim(JetonService.ID_PERSONNE);
            if (valeur instanceof Number nombre) {
                return nombre.intValue();
            }
        }
        if (principal instanceof UtilisateurConnecte utilisateur) {
            return utilisateur.idPersonne();
        }
        return null;
    }

    public record ContexteUtilisateur(Role role, Integer idPersonne, String siretExploitation, boolean representant) {

        boolean estRestreintExploitation() {
            return role == Role.ADHERENT || role == Role.RESPONSABLE_MATERIEL;
        }

        boolean appartientA(String siret) {
            return siretExploitation != null && siretExploitation.equals(siret);
        }
    }
}
