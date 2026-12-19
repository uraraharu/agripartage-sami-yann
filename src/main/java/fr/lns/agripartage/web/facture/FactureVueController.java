package fr.lns.agripartage.web.facture;

import fr.lns.agripartage.api.bontravail.BonTravailDTO;
import fr.lns.agripartage.api.exploitation.ExploitationDTO;
import fr.lns.agripartage.api.facture.FactureDTO;
import fr.lns.agripartage.api.facture.StatutFacture;
import fr.lns.agripartage.web.bontravail.BonTravailClientApi;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import fr.lns.agripartage.web.exploitation.ExploitationClientApi;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Écrans de facturation (tâche W9, RG45 à RG52) : liste et retards, génération de la facture du mois,
 * détail d'une facture avec ses bons, enregistrement du paiement.
 * <p>
 * Ne parle qu'à l'API, par les clients HTTP. Après une écriture réussie : redirection vers le détail
 * (POST → redirection → GET) avec un message de confirmation. Une erreur 4xx de l'API réaffiche le
 * formulaire avec les valeurs saisies et le message de l'API ; une 5xx part vers la page d'erreur commune.
 */
@Controller
@RequestMapping(FactureVueController.CHEMIN)
public class FactureVueController {

    static final String CHEMIN = "/factures";
    static final String VUE_LISTE = "facture/liste";
    static final String VUE_DETAIL = "facture/detail";
    static final String VUE_GENERATION = "facture/generation";
    static final String MESSAGE_SAISIE_ILLISIBLE = "Date ou mois illisible : utilisez le sélecteur du formulaire";

    private final FactureClientApi factures;
    private final ExploitationClientApi exploitations;
    private final BonTravailClientApi bons;
    private final Clock horloge;

    public FactureVueController(FactureClientApi factures, ExploitationClientApi exploitations,
                                BonTravailClientApi bons, Clock horloge) {
        this.factures = factures;
        this.exploitations = exploitations;
        this.bons = bons;
        this.horloge = horloge;
    }

    // ---------- Liste et retards ----------

    /** Liste des factures, filtrable par exploitation et par statut ({@code ?statut=EN_RETARD} : les retards). */
    @GetMapping
    public String lister(@RequestParam(required = false) String siret,
                         @RequestParam(required = false) StatutFacture statut,
                         Model model) {
        List<ExploitationDTO> adherents = exploitations.lister();
        Map<String, String> raisonsSociales = adherents.stream()
                .collect(Collectors.toMap(ExploitationDTO::siret, ExploitationDTO::raisonSociale, (a, b) -> a));
        LocalDate aujourdhui = LocalDate.now(horloge);
        List<FactureDTO> toutes = factures.lister(siret);
        List<LigneFacture> lignes = toutes.stream()
                .filter(facture -> statut == null || facture.statut() == statut)
                .map(facture -> LigneFacture.depuis(facture, raisonsSociales, aujourdhui))
                .toList();

        model.addAttribute("lignes", lignes);
        model.addAttribute("exploitations", adherents);
        model.addAttribute("siret", siret);
        model.addAttribute("statut", statut);
        model.addAttribute("statuts", StatutFacture.values());
        model.addAttribute("nbEnRetard", toutes.stream().filter(f -> f.statut() == StatutFacture.EN_RETARD).count());
        return VUE_LISTE;
    }

    // ---------- Génération de la facture du mois ----------

    @GetMapping("/generation")
    public String formulaireGeneration(@RequestParam(required = false) String siret, Model model) {
        GenerationFactureFormulaire formulaire = new GenerationFactureFormulaire();
        formulaire.setSiret(siret);
        formulaire.setMois(YearMonth.now(horloge).minusMonths(1));
        return afficherGeneration(formulaire, model);
    }

    @PostMapping("/generation")
    public String generer(@ModelAttribute("formulaire") GenerationFactureFormulaire formulaire,
                          BindingResult saisie, Model model, RedirectAttributes redirection) {
        Optional<String> erreurSaisie = saisie.hasErrors()
                ? Optional.of(MESSAGE_SAISIE_ILLISIBLE)
                : formulaire.champObligatoireManquant();
        if (erreurSaisie.isPresent()) {
            model.addAttribute(MessagesVue.ERREUR, erreurSaisie.get());
            return afficherGeneration(formulaire, model);
        }
        try {
            FactureDTO facture = factures.generer(formulaire.getSiret(), formulaire.getMois(),
                    formulaire.getDateEmission());
            redirection.addFlashAttribute(MessagesVue.SUCCES, "Facture " + facture.numFacture() + " générée");
            return redirectionDetail(facture.numFacture());
        } catch (ErreurApiException e) {
            return reafficherOuRelancer(e, model, () -> afficherGeneration(formulaire, model));
        }
    }

    private String afficherGeneration(GenerationFactureFormulaire formulaire, Model model) {
        model.addAttribute("formulaire", formulaire);
        model.addAttribute("exploitations", exploitations.lister());
        return VUE_GENERATION;
    }

    // ---------- Détail et paiement ----------

    @GetMapping("/{numFacture}")
    public String detail(@PathVariable String numFacture, Model model) {
        return afficherDetail(factures.trouver(numFacture), new PaiementFormulaire(LocalDate.now(horloge)), model);
    }

    @PostMapping("/{numFacture}/paiement")
    public String enregistrerPaiement(@PathVariable String numFacture,
                                      @ModelAttribute("paiement") PaiementFormulaire paiement,
                                      BindingResult saisie, Model model, RedirectAttributes redirection) {
        if (saisie.hasErrors() || paiement.getDatePaiement() == null) {
            model.addAttribute(MessagesVue.ERREUR,
                    saisie.hasErrors() ? MESSAGE_SAISIE_ILLISIBLE : PaiementFormulaire.MESSAGE_DATE_ABSENTE);
            return afficherDetail(factures.trouver(numFacture), paiement, model);
        }
        try {
            factures.enregistrerPaiement(numFacture, paiement.getDatePaiement());
            redirection.addFlashAttribute(MessagesVue.SUCCES, "Paiement de la facture " + numFacture + " enregistré");
            return redirectionDetail(numFacture);
        } catch (ErreurApiException e) {
            return reafficherOuRelancer(e, model,
                    () -> afficherDetail(factures.trouver(numFacture), paiement, model));
        }
    }

    private String afficherDetail(FactureDTO facture, PaiementFormulaire paiement, Model model) {
        List<BonTravailDTO> bonsFactures = facture.numBons().stream().map(bons::trouver).toList();
        model.addAttribute("facture", facture);
        model.addAttribute("exploitation", exploitations.trouver(facture.siretExploitation()));
        model.addAttribute("bons", bonsFactures);
        model.addAttribute("joursRetard", LigneFacture.joursRetard(facture, LocalDate.now(horloge)));
        model.addAttribute("paiement", paiement);
        return VUE_DETAIL;
    }

    // ---------- Outils ----------

    /** Erreur 4xx : le formulaire est réaffiché avec le message de l'API. Erreur 5xx : page d'erreur commune. */
    private static String reafficherOuRelancer(ErreurApiException e, Model model,
                                               Supplier<String> reafficher) {
        if (!e.estErreurClient()) {
            throw e;
        }
        model.addAttribute(MessagesVue.ERREUR, e.getMessage());
        return reafficher.get();
    }

    private static String redirectionDetail(String numFacture) {
        return "redirect:" + CHEMIN + "/" + numFacture;
    }
}
