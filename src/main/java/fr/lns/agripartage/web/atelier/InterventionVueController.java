package fr.lns.agripartage.web.atelier;

import fr.lns.agripartage.api.intervention.InterventionDTO;
import fr.lns.agripartage.api.intervention.TypeIntervention;
import fr.lns.agripartage.api.intervention.UtilisationPieceDTO;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;

/** Contrôleur MVC des écrans d'interventions d'atelier et de pièces consommées. */
@Controller
@RequestMapping("/interventions")
public class InterventionVueController {

    private final InterventionClientApi interventionClient;
    private final PieceClientApi pieceClient;

    public InterventionVueController(InterventionClientApi interventionClient, PieceClientApi pieceClient) {
        this.interventionClient = interventionClient;
        this.pieceClient = pieceClient;
    }

    /** Affiche la liste des interventions, filtrable par numéro d'inventaire matériel. */
    @GetMapping
    public String lister(@RequestParam(required = false) String numInventaire, Model model) {
        model.addAttribute("interventions", interventionClient.lister(numInventaire));
        model.addAttribute("numInventaire", numInventaire != null ? numInventaire : "");
        return "interventions/liste";
    }

    /** Affiche la fiche d'une intervention, le détail de ses coûts et ses pièces utilisées. */
    @GetMapping("/{numFiche}")
    public String detailler(@PathVariable String numFiche, Model model) {
        chargerModeleDetail(numFiche, new FormulaireUtilisationPiece(), model);
        return "interventions/detail";
    }

    /** Affiche le formulaire de création d'une intervention. */
    @GetMapping("/nouveau")
    public String formulaireCreation(Model model) {
        return preparerFormulaire(new FormulaireIntervention(), true, model);
    }

    /** Enregistre une nouvelle intervention puis redirige vers sa fiche détaillée. */
    @PostMapping
    public String creer(@ModelAttribute("formulaire") FormulaireIntervention formulaire,
                        Model model,
                        RedirectAttributes flash) {
        try {
            InterventionDTO creee = interventionClient.creer(formulaire.versDto());
            flash.addFlashAttribute(MessagesVue.SUCCES,
                    "Intervention " + creee.numFicheAtelier() + " enregistrée.");
            return "redirect:/interventions/" + encoderSegment(creee.numFicheAtelier());
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            return preparerFormulaire(formulaire, true, model);
        }
    }

    /** Affiche le formulaire de modification d'une intervention existante. */
    @GetMapping("/{numFiche}/modifier")
    public String formulaireModification(@PathVariable String numFiche, Model model) {
        InterventionDTO intervention = interventionClient.trouver(numFiche);
        return preparerFormulaire(FormulaireIntervention.depuis(intervention), false, model);
    }

    /** Enregistre la modification d'une intervention. */
    @PostMapping("/{numFiche}")
    public String modifier(@PathVariable String numFiche,
                           @ModelAttribute("formulaire") FormulaireIntervention formulaire,
                           Model model,
                           RedirectAttributes flash) {
        try {
            interventionClient.modifier(numFiche, formulaire.versDto(numFiche));
            flash.addFlashAttribute(MessagesVue.SUCCES, "Intervention mise à jour.");
            return "redirect:/interventions/" + encoderSegment(numFiche);
        } catch (ErreurApiException e) {
            formulaire.setNumFicheAtelier(numFiche);
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            return preparerFormulaire(formulaire, false, model);
        }
    }

    /** Supprime une intervention puis redirige vers la liste. */
    @PostMapping("/{numFiche}/supprimer")
    public String supprimer(@PathVariable String numFiche, RedirectAttributes flash) {
        try {
            interventionClient.supprimer(numFiche);
            flash.addFlashAttribute(MessagesVue.SUCCES, "Intervention " + numFiche + " supprimée.");
            return "redirect:/interventions";
        } catch (ErreurApiException e) {
            flash.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
            return "redirect:/interventions/" + encoderSegment(numFiche);
        }
    }

    /** Ajoute une pièce consommée sur une intervention. */
    @PostMapping("/{numFiche}/pieces")
    public String ajouterPiece(@PathVariable String numFiche,
                               @ModelAttribute("ajoutPiece") FormulaireUtilisationPiece ajoutPiece,
                               Model model,
                               RedirectAttributes flash) {
        try {
            interventionClient.ajouterPiece(numFiche, ajoutPiece.versDto());
            flash.addFlashAttribute(MessagesVue.SUCCES, "Pièce ajoutée à l'intervention.");
            return "redirect:/interventions/" + encoderSegment(numFiche);
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            chargerModeleDetail(numFiche, ajoutPiece, model);
            return "interventions/detail";
        }
    }

    /** Met à jour la quantité consommée d'une pièce sur une intervention. */
    @PostMapping("/{numFiche}/pieces/{refFournisseur}")
    public String modifierQuantitePiece(@PathVariable String numFiche,
                                        @PathVariable String refFournisseur,
                                        @RequestParam(required = false) Integer quantiteUtilisee,
                                        RedirectAttributes flash) {
        try {
            UtilisationPieceDTO dto = new UtilisationPieceDTO(refFournisseur, null, quantiteUtilisee, null, null);
            interventionClient.modifierQuantitePiece(numFiche, refFournisseur, dto);
            flash.addFlashAttribute(MessagesVue.SUCCES, "Quantité de la pièce " + refFournisseur + " mise à jour.");
        } catch (ErreurApiException e) {
            flash.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
        }
        return "redirect:/interventions/" + encoderSegment(numFiche);
    }

    /** Retire une pièce d'une intervention (et restitue le stock). */
    @PostMapping("/{numFiche}/pieces/{refFournisseur}/retirer")
    public String retirerPiece(@PathVariable String numFiche,
                               @PathVariable String refFournisseur,
                               RedirectAttributes flash) {
        try {
            interventionClient.retirerPiece(numFiche, refFournisseur);
            flash.addFlashAttribute(MessagesVue.SUCCES, "Pièce " + refFournisseur + " retirée de l'intervention.");
        } catch (ErreurApiException e) {
            flash.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
        }
        return "redirect:/interventions/" + encoderSegment(numFiche);
    }

    private void chargerModeleDetail(String numFiche, FormulaireUtilisationPiece ajoutPiece, Model model) {
        model.addAttribute("intervention", interventionClient.trouver(numFiche));
        model.addAttribute("piecesUtilisees", interventionClient.listerPieces(numFiche));
        model.addAttribute("cataloguePieces", pieceClient.lister());
        model.addAttribute("ajoutPiece", ajoutPiece);
    }

    private String preparerFormulaire(FormulaireIntervention formulaire, boolean creation, Model model) {
        model.addAttribute("formulaire", formulaire);
        model.addAttribute("creation", creation);
        model.addAttribute("typesIntervention", TypeIntervention.values());
        return "interventions/formulaire";
    }

    private static String encoderSegment(String valeur) {
        return UriUtils.encodePathSegment(valeur, StandardCharsets.UTF_8);
    }
}
