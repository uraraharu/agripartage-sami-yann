package fr.lns.agripartage.web.atelier;

import fr.lns.agripartage.api.piece.PieceDTO;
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

/** Contrôleur MVC des écrans du catalogue et du stock de pièces d'atelier. */
@Controller
@RequestMapping("/pieces")
public class PieceVueController {

    private final PieceClientApi pieceClient;

    public PieceVueController(PieceClientApi pieceClient) {
        this.pieceClient = pieceClient;
    }

    /** Affiche le catalogue des pièces avec leur niveau de stock et réapprovisionnement rapide. */
    @GetMapping
    public String lister(Model model) {
        model.addAttribute("pieces", pieceClient.lister());
        return "pieces/liste";
    }

    /** Affiche le formulaire de création d'une pièce. */
    @GetMapping("/nouveau")
    public String formulaireCreation(Model model) {
        return preparerFormulaire(new FormulairePiece(), true, model);
    }

    /** Crée une pièce dans le catalogue. */
    @PostMapping
    public String creer(@ModelAttribute("formulaire") FormulairePiece formulaire,
                        Model model,
                        RedirectAttributes flash) {
        try {
            PieceDTO creee = pieceClient.creer(formulaire.versDto());
            flash.addFlashAttribute(MessagesVue.SUCCES,
                    "Pièce " + creee.refFournisseur() + " ajoutée au catalogue.");
            return "redirect:/pieces";
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            return preparerFormulaire(formulaire, true, model);
        }
    }

    /** Affiche le formulaire de modification d'une pièce. */
    @GetMapping("/{refFournisseur}/modifier")
    public String formulaireModification(@PathVariable String refFournisseur, Model model) {
        PieceDTO piece = pieceClient.trouver(refFournisseur);
        return preparerFormulaire(FormulairePiece.depuis(piece), false, model);
    }

    /** Met à jour une pièce existante. */
    @PostMapping("/{refFournisseur}")
    public String modifier(@PathVariable String refFournisseur,
                           @ModelAttribute("formulaire") FormulairePiece formulaire,
                           Model model,
                           RedirectAttributes flash) {
        try {
            pieceClient.modifier(refFournisseur, formulaire.versDto(refFournisseur));
            flash.addFlashAttribute(MessagesVue.SUCCES, "Pièce " + refFournisseur + " mise à jour.");
            return "redirect:/pieces";
        } catch (ErreurApiException e) {
            formulaire.setRefFournisseur(refFournisseur);
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            return preparerFormulaire(formulaire, false, model);
        }
    }

    /** Réapprovisionne le stock d'une pièce. */
    @PostMapping("/{refFournisseur}/reapprovisionner")
    public String reapprovisionner(@PathVariable String refFournisseur,
                                   @RequestParam(required = false) Integer quantite,
                                   RedirectAttributes flash) {
        try {
            PieceDTO maj = pieceClient.reapprovisionner(refFournisseur, quantite);
            flash.addFlashAttribute(MessagesVue.SUCCES,
                    "Stock de " + refFournisseur + " réapprovisionné (" + maj.quantiteStock() + " en stock).");
        } catch (ErreurApiException e) {
            flash.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
        }
        return "redirect:/pieces";
    }

    /** Supprime une pièce du catalogue. */
    @PostMapping("/{refFournisseur}/supprimer")
    public String supprimer(@PathVariable String refFournisseur, RedirectAttributes flash) {
        try {
            pieceClient.supprimer(refFournisseur);
            flash.addFlashAttribute(MessagesVue.SUCCES, "Pièce " + refFournisseur + " supprimée.");
        } catch (ErreurApiException e) {
            flash.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
        }
        return "redirect:/pieces";
    }

    private String preparerFormulaire(FormulairePiece formulaire, boolean creation, Model model) {
        model.addAttribute("formulaire", formulaire);
        model.addAttribute("creation", creation);
        return "pieces/formulaire";
    }
}
