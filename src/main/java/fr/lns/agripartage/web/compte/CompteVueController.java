package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.api.compte.CompteDTO;
import fr.lns.agripartage.api.compte.Role;
import fr.lns.agripartage.web.commun.ErreurApiException;
import fr.lns.agripartage.web.commun.MessagesVue;
import fr.lns.agripartage.web.exploitation.PersonneClientApi;
import fr.lns.agripartage.web.salarie.SalarieClientApi;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

/** Écran des comptes de connexion : liste, création et réinitialisation du mot de passe, réservées à l'administrateur. */
@Controller
@RequestMapping(CompteVueController.CHEMIN)
public class CompteVueController {

    static final String CHEMIN = "/comptes";
    private static final String VUE_LISTE = "comptes/liste";
    private static final String VUE_MOT_DE_PASSE = "comptes/mot-de-passe";
    private static final String VUE_FORMULAIRE = "comptes/formulaire";

    private final CompteClientApi comptes;
    private final PersonneClientApi personnes;
    private final SalarieClientApi salaries;

    public CompteVueController(CompteClientApi comptes, PersonneClientApi personnes, SalarieClientApi salaries) {
        this.comptes = comptes;
        this.personnes = personnes;
        this.salaries = salaries;
    }

    /**
     * Ligne de la liste.
     *
     * @param reinitialisable faux pour son propre compte, dont le mot de passe se change dans « Mot de passe »
     */
    public record LigneCompte(Integer id, String identifiant, String titulaire, String role,
                              boolean motDePasseProvisoire, boolean reinitialisable) {
    }

    @GetMapping
    public String lister(Principal connecte, Model modele) {
        String moi = connecte == null ? null : connecte.getName();
        Titulaires titulaires = chargerTitulaires();
        modele.addAttribute("comptes", comptes.lister().stream()
                .map(c -> new LigneCompte(c.id(), c.identifiant(), titulaires.nomDe(c), c.role().getLibelle(),
                        c.motDePasseProvisoire(), !c.identifiant().equals(moi)))
                .toList());
        return VUE_LISTE;
    }

    @GetMapping("/nouveau")
    public String formulaireCreation(Model modele) {
        return afficherFormulaire(new FormulaireCompte(), modele);
    }

    @PostMapping
    public String creer(@ModelAttribute("compte") FormulaireCompte formulaire,
                        RedirectAttributes redirection,
                        Model modele) {
        try {
            CompteDTO cree = comptes.creer(formulaire.versCreation());
            redirection.addFlashAttribute(MessagesVue.SUCCES,
                    "Le compte a été créé. Identifiant de connexion : " + cree.identifiant());
            return "redirect:" + CHEMIN;
        } catch (ErreurApiException e) {
            if (!e.estErreurClient()) {
                throw e;
            }
            modele.addAttribute(MessagesVue.ERREUR, e.getMessage());
            return afficherFormulaire(formulaire, modele);
        }
    }

    @GetMapping("/{id}/mot-de-passe")
    public String formulaireMotDePasse(@PathVariable Integer id, Model modele) {
        return afficherMotDePasse(comptes.trouver(id), modele);
    }

    @PostMapping("/{id}/mot-de-passe")
    public String reinitialiserMotDePasse(@PathVariable Integer id, @RequestParam String motDePasse,
                                          RedirectAttributes redirection, Model modele) {
        CompteDTO compte = comptes.trouver(id);
        try {
            comptes.reinitialiserMotDePasse(id, motDePasse);
            redirection.addFlashAttribute(MessagesVue.SUCCES, "Le mot de passe de " + compte.identifiant()
                    + " a été réinitialisé. Transmettez-lui le mot de passe provisoire.");
            return "redirect:" + CHEMIN;
        } catch (ErreurApiException e) {
            if (!e.estErreurClient()) {
                throw e;
            }
            modele.addAttribute(MessagesVue.ERREUR, e.getMessage());
            return afficherMotDePasse(compte, modele);
        }
    }

    private String afficherMotDePasse(CompteDTO compte, Model modele) {
        modele.addAttribute("compte", compte);
        modele.addAttribute("titulaire", chargerTitulaires().nomDe(compte));
        return VUE_MOT_DE_PASSE;
    }

    private String afficherFormulaire(FormulaireCompte formulaire, Model modele) {
        Titulaires titulaires = chargerTitulaires();
        List<CompteDTO> existants = comptes.lister();
        modele.addAttribute("compte", formulaire);
        modele.addAttribute("personnes", titulaires.personnesSansCompte(existants));
        modele.addAttribute("salaries", titulaires.salariesSansCompte(existants));
        modele.addAttribute("rolesPersonne", Role.pourPersonne());
        modele.addAttribute("rolesSalarie", Role.pourSalarie());
        return VUE_FORMULAIRE;
    }

    private Titulaires chargerTitulaires() {
        return new Titulaires(personnes.lister(), salaries.lister());
    }
}
