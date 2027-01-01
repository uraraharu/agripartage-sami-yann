package fr.lns.agripartage.web.commun;

import fr.lns.agripartage.api.materiel.EtatMateriel;
import fr.lns.agripartage.api.reservation.EtatReservation;
import fr.lns.agripartage.api.reservation.ReservationDTO;
import fr.lns.agripartage.web.facture.FactureClientApi;
import fr.lns.agripartage.web.materiel.MaterielClientApi;
import fr.lns.agripartage.web.reservation.ReservationClientApi;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Page d'accueil et tableau de bord de l'interface web (tâche W10) :
 * réservations du jour, matériels en panne et factures en retard.
 */
@Controller
public class AccueilVueController {

    static final String VUE_ACCUEIL = "accueil";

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
    public String accueil(Model model) {
        LocalDate aujourdhui = LocalDate.now();
        List<ReservationDTO> reservationsDuJour = reservationClient.lister().stream()
                .filter(reservation -> estActiveLe(reservation, aujourdhui))
                .sorted(Comparator.comparing(ReservationDTO::debut))
                .toList();

        model.addAttribute("dateDuJour", aujourdhui);
        model.addAttribute("reservationsDuJour", reservationsDuJour);
        model.addAttribute("materielsEnPanne", materielClient.lister(EtatMateriel.EN_PANNE));
        model.addAttribute("facturesEnRetard", factureClient.listerEnRetard());
        return VUE_ACCUEIL;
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
