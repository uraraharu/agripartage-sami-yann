package fr.lns.agripartage.web.commun;

import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.api.materiel.EtatMateriel;
import fr.lns.agripartage.api.reservation.EtatReservation;
import fr.lns.agripartage.api.reservation.ReservationDTO;
import fr.lns.agripartage.web.facture.FactureClientApi;
import fr.lns.agripartage.web.materiel.MaterielClientApi;
import fr.lns.agripartage.web.reservation.ReservationClientApi;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Page d'accueil et tableau de bord de l'interface web (tâche W10, filtrée par rôle S2) :
 * réservations du jour, matériels en panne et factures en retard selon les droits du compte connecté.
 */
@Controller
public class AccueilVueController {

    static final String VUE_ACCUEIL = "accueil";

    private static final Set<String> ROLES_RESERVATIONS = Set.of(
            Role.ADHERENT.autorite(),
            Role.RESPONSABLE_MATERIEL.autorite(),
            Role.TRESORIERE.autorite(),
            Role.ADMINISTRATEUR.autorite());
    private static final Set<String> ROLES_FACTURES = Set.of(
            Role.ADHERENT.autorite(),
            Role.RESPONSABLE_MATERIEL.autorite(),
            Role.TRESORIERE.autorite(),
            Role.ADMINISTRATEUR.autorite());

    private final ReservationClientApi reservationClient;
    private final MaterielClientApi materielClient;
    private final FactureClientApi factureClient;

    public AccueilVueController(ReservationClientApi reservationClient,
                                MaterielClientApi materielClient,
                                FactureClientApi factureClient) {
        this.reservationClient = reservationClient;
        this.materielClient = materielClient;
        this.factureClient = factureClient;
    }

    @GetMapping("/")
    public String accueil(Authentication authentification, Model model) {
        LocalDate aujourdhui = LocalDate.now();
        boolean voirReservations = peutVoir(authentification, ROLES_RESERVATIONS);
        boolean voirFactures = peutVoir(authentification, ROLES_FACTURES);

        List<ReservationDTO> reservationsDuJour = voirReservations
                ? reservationClient.lister().stream()
                        .filter(reservation -> estActiveLe(reservation, aujourdhui))
                        .sorted(Comparator.comparing(ReservationDTO::debut))
                        .toList()
                : List.of();

        model.addAttribute("dateDuJour", aujourdhui);
        model.addAttribute("peutVoirReservations", voirReservations);
        model.addAttribute("peutVoirFactures", voirFactures);
        model.addAttribute("reservationsDuJour", reservationsDuJour);
        model.addAttribute("materielsEnPanne", materielClient.lister(EtatMateriel.EN_PANNE));
        model.addAttribute("facturesEnRetard", voirFactures ? factureClient.listerEnRetard() : List.of());
        return VUE_ACCUEIL;
    }

    private static boolean peutVoir(Authentication authentification, Set<String> autoritesPermises) {
        if (authentification == null) {
            return true;
        }
        return authentification.getAuthorities().stream()
                .anyMatch(autorite -> autoritesPermises.contains(autorite.getAuthority()));
    }

    static boolean estActiveLe(ReservationDTO reservation, LocalDate jour) {
        if (reservation.statut() == EtatReservation.ANNULEE) {
            return false;
        }
        LocalDate dateDebut = reservation.debut().toLocalDate();
        LocalDate dateFin = reservation.fin().toLocalDate();
        return !dateDebut.isAfter(jour) && !dateFin.isBefore(jour);
    }
}
