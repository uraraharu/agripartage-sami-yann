package fr.lns.agripartage.web.reservation;

import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.api.reservation.EtatReservation;
import fr.lns.agripartage.api.reservation.ReservationDTO;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import fr.lns.agripartage.web.commun.UtilisateurConnecte;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Contrôleur web des réservations : planning par matériel, demande, modification, confirmation
 * par le responsable, annulation et détection visuelle des conflits (RG20 à RG26).
 */
@Controller
@RequestMapping(ReservationVueController.CHEMIN)
public class ReservationVueController {

    static final String CHEMIN = "/reservations";

    private final ReservationClientApi clientApi;

    public ReservationVueController(ReservationClientApi clientApi) {
        this.clientApi = clientApi;
    }

    @GetMapping
    public String lister(@RequestParam(required = false) String numInventaire, Model model) {
        String filtre = normaliser(numInventaire);
        List<ReservationDTO> reservations = (filtre != null)
                ? clientApi.listerParMateriel(filtre)
                : clientApi.lister();
        model.addAttribute("reservations", reservations);
        model.addAttribute("numInventaire", filtre);
        model.addAttribute("conflits", detecterConflits(reservations));
        return "reservations/liste";
    }

    @GetMapping("/nouvelle")
    public String formulaireCreation(@RequestParam(required = false) String numInventaire, Model model) {
        FormulaireReservation formulaire = new FormulaireReservation();
        formulaire.setNumInventaireMateriel(normaliser(numInventaire));
        model.addAttribute("reservation", formulaire);
        model.addAttribute("creation", true);
        return "reservations/formulaire";
    }

    @PostMapping
    public String creer(@ModelAttribute("reservation") FormulaireReservation formulaire,
                        RedirectAttributes redirection,
                        Model model) {
        try {
            ReservationDTO creee = clientApi.creer(formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "La réservation " + creee.numReservation() + " a été enregistrée.");
            return "redirect:" + CHEMIN + "/" + creee.numReservation();
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            model.addAttribute("creation", true);
            return "reservations/formulaire";
        }
    }

    @GetMapping("/{numReservation}")
    public String detail(@PathVariable String numReservation,
                         @AuthenticationPrincipal UtilisateurConnecte utilisateur,
                         Model model) {
        ReservationDTO reservation = clientApi.trouver(numReservation);
        List<ReservationDTO> memeMateriel = clientApi.listerParMateriel(reservation.numInventaireMateriel());
        List<ReservationDTO> conflits = memeMateriel.stream()
                .filter(autre -> seChevauchent(reservation, autre))
                .toList();
        boolean peutConfirmer = utilisateur == null
                || utilisateur.role() == null
                || utilisateur.role() == Role.RESPONSABLE_MATERIEL
                || utilisateur.role() == Role.ADMINISTRATEUR;
        model.addAttribute("reservation", reservation);
        model.addAttribute("conflits", conflits);
        model.addAttribute("peutConfirmer", peutConfirmer);
        model.addAttribute("idConfirmateurParDefaut",
                utilisateur != null && utilisateur.role() == Role.RESPONSABLE_MATERIEL
                        ? utilisateur.idPersonne() : null);
        return "reservations/detail";
    }

    @GetMapping("/{numReservation}/modifier")
    public String formulaireModification(@PathVariable String numReservation, Model model) {
        ReservationDTO reservation = clientApi.trouver(numReservation);
        model.addAttribute("reservation", FormulaireReservation.depuis(reservation));
        model.addAttribute("creation", false);
        return "reservations/formulaire";
    }

    @PostMapping("/{numReservation}")
    public String modifier(@PathVariable String numReservation,
                           @ModelAttribute("reservation") FormulaireReservation formulaire,
                           RedirectAttributes redirection,
                           Model model) {
        formulaire.setNumReservation(numReservation);
        try {
            clientApi.modifier(numReservation, formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "La réservation " + numReservation + " a été modifiée.");
            return "redirect:" + CHEMIN + "/" + numReservation;
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            model.addAttribute("creation", false);
            return "reservations/formulaire";
        }
    }

    @PostMapping("/{numReservation}/confirmer")
    public String confirmer(@PathVariable String numReservation,
                            @RequestParam(required = false) Integer idConfirmateur,
                            @AuthenticationPrincipal UtilisateurConnecte utilisateur,
                            RedirectAttributes redirection) {
        Integer idConfirmateurEffectif = idConfirmateur != null
                ? idConfirmateur
                : (utilisateur != null ? utilisateur.idPersonne() : null);
        if (idConfirmateurEffectif == null) {
            redirection.addFlashAttribute(MessagesVue.ERREUR,
                    "L'identifiant du responsable confirmateur est obligatoire.");
            return "redirect:" + CHEMIN + "/" + numReservation;
        }
        try {
            clientApi.confirmer(numReservation, idConfirmateurEffectif);
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "La réservation " + numReservation + " est confirmée.");
        } catch (ErreurApiException e) {
            redirection.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
        }
        return "redirect:" + CHEMIN + "/" + numReservation;
    }

    @PostMapping("/{numReservation}/annuler")
    public String annuler(@PathVariable String numReservation, RedirectAttributes redirection) {
        try {
            clientApi.annuler(numReservation);
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "La réservation " + numReservation + " a été annulée.");
        } catch (ErreurApiException e) {
            redirection.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
        }
        return "redirect:" + CHEMIN + "/" + numReservation;
    }

    @PostMapping("/{numReservation}/supprimer")
    public String supprimer(@PathVariable String numReservation, RedirectAttributes redirection) {
        try {
            clientApi.supprimer(numReservation);
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "La réservation " + numReservation + " a été supprimée.");
            return "redirect:" + CHEMIN;
        } catch (ErreurApiException e) {
            redirection.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
            return "redirect:" + CHEMIN + "/" + numReservation;
        }
    }

    /** Repère les réservations actives qui se chevauchent sur un même matériel (RG22, RG25). */
    private static Set<String> detecterConflits(List<ReservationDTO> reservations) {
        Set<String> enConflit = new HashSet<>();
        for (int i = 0; i < reservations.size(); i++) {
            ReservationDTO a = reservations.get(i);
            for (int j = i + 1; j < reservations.size(); j++) {
                ReservationDTO b = reservations.get(j);
                if (seChevauchent(a, b)) {
                    enConflit.add(a.numReservation());
                    enConflit.add(b.numReservation());
                }
            }
        }
        return enConflit;
    }

    private static boolean seChevauchent(ReservationDTO a, ReservationDTO b) {
        if (a == null || b == null || Objects.equals(a.numReservation(), b.numReservation())) {
            return false;
        }
        if (a.statut() == EtatReservation.ANNULEE || b.statut() == EtatReservation.ANNULEE) {
            return false;
        }
        if (!Objects.equals(a.numInventaireMateriel(), b.numInventaireMateriel())) {
            return false;
        }
        return a.debut() != null && a.fin() != null && b.debut() != null && b.fin() != null
                && a.debut().isBefore(b.fin()) && b.debut().isBefore(a.fin());
    }

    private static String normaliser(String valeur) {
        return (valeur == null || valeur.isBlank()) ? null : valeur.strip();
    }
}
