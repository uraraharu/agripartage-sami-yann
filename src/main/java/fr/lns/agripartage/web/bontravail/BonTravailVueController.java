package fr.lns.agripartage.web.bontravail;

import fr.lns.agripartage.api.bontravail.BonTravailDTO;
import fr.lns.agripartage.api.materiel.EtatMateriel;
import fr.lns.agripartage.api.materiel.MaterielDTO;
import fr.lns.agripartage.api.materiel.TypeMateriel;
import fr.lns.agripartage.web.categorie.CategorieClientApi;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import fr.lns.agripartage.web.materiel.MaterielClientApi;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Contrôleur web des bons de travail (RG27 à RG35) : liste avec montants HT, saisie après utilisation,
 * fiche, correction et suppression d'un bon non facturé.
 * <ul>
 *   <li>RG30 : les compteurs ne sont demandés que pour un automoteur ; le compteur de départ est proposé à partir
 *       du compteur actuel du matériel ;</li>
 *   <li>RG33, RG35, RG37 : chauffeur (matricule) et heures facturées, contrôlés par l'API ;</li>
 *   <li>RG46 : un bon facturé n'est plus modifiable ni supprimable (boutons masqués, refus de l'API affiché).</li>
 * </ul>
 * La personne qui remplit le bon et le chauffeur sont saisis par leur identifiant : les écrans des personnes (W2)
 * et des salariés (W3) ne sont pas encore faits.
 */
@Controller
@RequestMapping(BonTravailVueController.CHEMIN)
public class BonTravailVueController {

    static final String CHEMIN = "/bons-travail";
    static final String VUE_LISTE = "bons-travail/liste";
    static final String VUE_FORMULAIRE = "bons-travail/formulaire";
    static final String VUE_DETAIL = "bons-travail/detail";

    private final BonTravailClientApi clientApi;
    private final MaterielClientApi materielClientApi;
    private final CategorieClientApi categorieClientApi;
    private final Clock horloge;

    public BonTravailVueController(BonTravailClientApi clientApi, MaterielClientApi materielClientApi,
                                   CategorieClientApi categorieClientApi, Clock horloge) {
        this.clientApi = clientApi;
        this.materielClientApi = materielClientApi;
        this.categorieClientApi = categorieClientApi;
        this.horloge = horloge;
    }

    @GetMapping
    public String lister(@RequestParam(required = false) String numInventaire, Model model) {
        String filtre = normaliser(numInventaire);
        List<BonTravailDTO> bons = clientApi.lister(filtre);
        model.addAttribute("bons", bons);
        model.addAttribute("numInventaire", filtre);
        model.addAttribute("totalHT", totalHT(bons));
        model.addAttribute("nombreNonChiffres", bons.stream().filter(bon -> bon.montantHT() == null).count());
        return VUE_LISTE;
    }

    /**
     * Saisie d'un bon après utilisation : date du jour proposée ; si le matériel est connu (lien depuis sa fiche),
     * seuls les champs de sa famille sont affichés et le compteur de départ reprend son compteur actuel (RG30).
     */
    @GetMapping("/nouveau")
    public String formulaireCreation(@RequestParam(required = false) String numInventaire, Model model) {
        FormulaireBonTravail formulaire = new FormulaireBonTravail();
        formulaire.setDateBon(LocalDate.now(horloge));
        formulaire.setNumInventaireMateriel(normaliser(numInventaire));
        List<MaterielDTO> materiels = materielsUtilisables();
        MaterielDTO choisi = materielChoisi(formulaire.getNumInventaireMateriel(), materiels);
        if (choisi != null && choisi.type() == TypeMateriel.AUTOMOTEUR) {
            formulaire.setCompteurDepart(choisi.compteurHoraire());
        }
        return afficherFormulaire(formulaire, true, materiels, model);
    }

    @PostMapping
    public String creer(@ModelAttribute("bon") FormulaireBonTravail formulaire,
                        RedirectAttributes redirection, Model model) {
        try {
            BonTravailDTO cree = clientApi.creer(formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES, messageEnregistrement("enregistré", cree));
            return redirectionFiche(cree.numBon());
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            return afficherFormulaire(formulaire, true, materielsUtilisables(), model);
        }
    }

    @GetMapping("/{numBon}")
    public String detail(@PathVariable String numBon, Model model) {
        BonTravailDTO bon = clientApi.trouver(numBon);
        MaterielDTO materiel = materielClientApi.trouver(bon.numInventaireMateriel());
        model.addAttribute("bon", bon);
        model.addAttribute("materiel", materiel);
        model.addAttribute("categorie", categorieClientApi.trouver(materiel.idCategorie()));
        return VUE_DETAIL;
    }

    @GetMapping("/{numBon}/modifier")
    public String formulaireModification(@PathVariable String numBon, Model model) {
        FormulaireBonTravail formulaire = FormulaireBonTravail.depuis(clientApi.trouver(numBon));
        return afficherFormulaire(formulaire, false, materielDuBon(formulaire), model);
    }

    /** Le matériel et la personne qui a rempli le bon sont figés : affichés en lecture seule (RG28). */
    @PostMapping("/{numBon}")
    public String modifier(@PathVariable String numBon,
                           @ModelAttribute("bon") FormulaireBonTravail formulaire,
                           RedirectAttributes redirection, Model model) {
        formulaire.setNumBon(numBon);
        try {
            BonTravailDTO modifie = clientApi.modifier(numBon, formulaire.versDto());
            redirection.addFlashAttribute(MessagesVue.SUCCES, messageEnregistrement("corrigé", modifie));
            return redirectionFiche(numBon);
        } catch (ErreurApiException e) {
            model.addAttribute(MessagesVue.ERREUR, e.getMessage());
            return afficherFormulaire(formulaire, false, materielDuBon(formulaire), model);
        }
    }

    @PostMapping("/{numBon}/supprimer")
    public String supprimer(@PathVariable String numBon, RedirectAttributes redirection) {
        try {
            clientApi.supprimer(numBon);
            redirection.addFlashAttribute(MessagesVue.SUCCES, "Le bon " + numBon + " a été supprimé.");
            return "redirect:" + CHEMIN;
        } catch (ErreurApiException e) {
            redirection.addFlashAttribute(MessagesVue.ERREUR, e.getMessage());
            return redirectionFiche(numBon);
        }
    }

    // ---------- Outils ----------

    private String afficherFormulaire(FormulaireBonTravail formulaire, boolean creation,
                                      List<MaterielDTO> materiels, Model model) {
        model.addAttribute("bon", formulaire);
        model.addAttribute("creation", creation);
        model.addAttribute("materiels", materiels);
        model.addAttribute("materielChoisi", materielChoisi(formulaire.getNumInventaireMateriel(), materiels));
        return VUE_FORMULAIRE;
    }

    /** RG13 : un matériel réformé ne peut plus être utilisé, il n'est pas proposé à la saisie. */
    private List<MaterielDTO> materielsUtilisables() {
        return materielClientApi.lister(null).stream()
                .filter(materiel -> materiel.etat() != EtatMateriel.REFORME)
                .toList();
    }

    private List<MaterielDTO> materielDuBon(FormulaireBonTravail formulaire) {
        return List.of(materielClientApi.trouver(formulaire.getNumInventaireMateriel()));
    }

    private static MaterielDTO materielChoisi(String numInventaire, List<MaterielDTO> materiels) {
        if (numInventaire == null) {
            return null;
        }
        return materiels.stream()
                .filter(materiel -> numInventaire.equals(materiel.numInventaire()))
                .findFirst()
                .orElse(null);
    }

    /** Somme des montants HT connus ; les bons non chiffrés (tarif ou taux manquant) sont comptés à part. */
    static BigDecimal totalHT(List<BonTravailDTO> bons) {
        return bons.stream()
                .map(BonTravailDTO::montantHT)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    private static String messageEnregistrement(String action, BonTravailDTO bon) {
        String message = "Le bon " + bon.numBon() + " a été " + action + ".";
        return bon.montantHT() == null
                ? message + " Montant HT non calculable : tarif de la catégorie ou taux du chauffeur manquant pour "
                        + bon.dateBon().getYear() + "."
                : message;
    }

    private static String normaliser(String valeur) {
        return (valeur == null || valeur.isBlank()) ? null : valeur.strip();
    }

    private static String redirectionFiche(String numBon) {
        return "redirect:" + CHEMIN + "/" + numBon;
    }
}
