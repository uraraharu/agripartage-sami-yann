package fr.lns.agripartage.api.compte;

import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.personne.Personne;
import fr.lns.agripartage.api.personne.PersonneService;
import fr.lns.agripartage.api.salarie.Salarie;
import fr.lns.agripartage.api.salarie.SalarieService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Cas d'utilisation des comptes. Seul endroit où un mot de passe en clair est contrôlé puis haché. */
@Service
public class CompteService {

    private static final Logger LOG = LoggerFactory.getLogger(CompteService.class);
    static final int LONGUEUR_MIN_MOT_DE_PASSE = 12;
    /** BCrypt ignore tout ce qui dépasse 72 octets. */
    static final int OCTETS_MAX_MOT_DE_PASSE = 72;

    private final CompteRepository repository;
    private final PersonneService personneService;
    private final SalarieService salarieService;
    private final PasswordEncoder encodeur;

    public CompteService(CompteRepository repository, PersonneService personneService,
                         SalarieService salarieService, PasswordEncoder encodeur) {
        this.repository = repository;
        this.personneService = personneService;
        this.salarieService = salarieService;
        this.encodeur = encodeur;
    }

    @Transactional(readOnly = true)
    public List<Compte> lister() {
        return repository.findAllByOrderByIdentifiant();
    }

    @Transactional(readOnly = true)
    public Compte trouver(Integer id) {
        return repository.findAvecTitulaireById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Aucun compte avec l'identifiant " + id));
    }

    /**
     * Crée le compte d'une personne ou d'un salarié : exactement un titulaire, qui n'a pas déjà un compte.
     * L'identifiant est généré depuis le nom du titulaire ({@code prenom.nom}) ; celui du DTO est ignoré.
     */
    @Transactional
    public Compte creer(CompteDTO donnees) {
        boolean pourSalarie = donnees.matriculeSalarie() != null && !donnees.matriculeSalarie().isBlank();
        if ((donnees.idPersonne() != null) == pourSalarie) {
            throw new IllegalArgumentException("Le compte doit être lié à une personne ou à un salarié, pas aux deux");
        }
        String empreinte = hacher(donnees.motDePasse());
        Role role = donnees.role() != null ? donnees.role() : (pourSalarie ? Role.MECANICIEN : Role.ADHERENT);
        Compte compte = pourSalarie
                ? pourSalarie(salarieService.trouver(donnees.matriculeSalarie()), empreinte, role)
                : pourPersonne(personneService.trouver(donnees.idPersonne()), empreinte, role);
        verifierTitulaireSansCompte(compte);
        return repository.save(compte);
    }

    /** Crée le compte d'administration si aucun compte n'existe ; renvoie faux si la base en contient déjà. */
    @Transactional
    public boolean creerAdministrationSiAucunCompte(String identifiant, String motDePasse) {
        if (repository.count() > 0) {
            return false;
        }
        repository.save(Compte.administration(identifiant, hacher(motDePasse)));
        return true;
    }

    @Transactional(readOnly = true)
    public boolean aucunCompte() {
        return repository.count() == 0;
    }

    /**
     * Remplace le mot de passe du compte identifié, après vérification du mot de passe actuel (S4).
     * Le nouveau mot de passe doit respecter les mêmes règles de longueur et différer de l'actuel.
     */
    @Transactional
    public void changerMotDePasse(String identifiant, String motDePasseActuel, String nouveauMotDePasse) {
        String id = Compte.normaliser(identifiant);
        Compte compte = repository.findByIdentifiant(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Aucun compte pour l'identifiant " + id));
        if (motDePasseActuel == null || !encodeur.matches(motDePasseActuel, compte.getEmpreinteMotDePasse())) {
            throw new IllegalArgumentException("Le mot de passe actuel est incorrect");
        }
        String empreinte = hacher(nouveauMotDePasse);
        if (encodeur.matches(nouveauMotDePasse, compte.getEmpreinteMotDePasse())) {
            throw new IllegalArgumentException("Le nouveau mot de passe doit être différent du mot de passe actuel");
        }
        compte.changerMotDePasse(empreinte);
        repository.save(compte);
    }

    /**
     * Remplace le mot de passe oublié d'un autre compte par un mot de passe provisoire.
     * Refusé pour son propre compte : le changement normal, lui, demande le mot de passe actuel.
     *
     * @param demandeur identifiant de l'administrateur connecté
     */
    @Transactional
    public void reinitialiserMotDePasse(Integer id, String nouveauMotDePasse, String demandeur) {
        Compte compte = trouver(id);
        String empreinte = hacher(nouveauMotDePasse);
        if (compte.getIdentifiant().equals(Compte.normaliser(demandeur))) {
            throw new IllegalStateException(
                    "Pour changer votre propre mot de passe, utilisez le lien « Mot de passe » en haut de page");
        }
        compte.reinitialiserMotDePasse(empreinte);
        repository.save(compte);
        LOG.info("Mot de passe du compte « {} » réinitialisé par « {} »", compte.getIdentifiant(), demandeur);
    }

    private Compte pourSalarie(Salarie salarie, String empreinte, Role role) {
        return new Compte(genererIdentifiant(salarie.getPrenom(), salarie.getNom()), empreinte, salarie, role);
    }

    private Compte pourPersonne(Personne personne, String empreinte, Role role) {
        return new Compte(genererIdentifiant(personne.getPrenom(), personne.getNom()), empreinte, personne, role);
    }

    private String genererIdentifiant(String prenom, String nom) {
        return IdentifiantCompte.generer(prenom, nom, repository::existsByIdentifiant);
    }

    private void verifierTitulaireSansCompte(Compte compte) {
        if (compte.getPersonne() != null && repository.existsByPersonneId(compte.getPersonne().getId())) {
            throw new IllegalStateException("Cette personne a déjà un compte");
        }
        if (compte.getSalarie() != null && repository.existsBySalarieMatricule(compte.getSalarie().getMatricule())) {
            throw new IllegalStateException("Ce salarié a déjà un compte");
        }
    }

    private String hacher(String motDePasse) {
        if (motDePasse == null || motDePasse.isBlank() || motDePasse.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            throw new IllegalArgumentException(
                    "Le mot de passe doit compter au moins " + LONGUEUR_MIN_MOT_DE_PASSE + " caractères");
        }
        if (motDePasse.getBytes(StandardCharsets.UTF_8).length > OCTETS_MAX_MOT_DE_PASSE) {
            throw new IllegalArgumentException("Le mot de passe est trop long (" + OCTETS_MAX_MOT_DE_PASSE
                    + " octets au plus, une lettre accentuée en compte deux)");
        }
        return encodeur.encode(motDePasse);
    }
}
