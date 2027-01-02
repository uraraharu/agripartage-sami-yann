package fr.lns.agripartage.api.compte;

import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.personne.PersonneService;
import fr.lns.agripartage.api.salarie.SalarieService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Cas d'utilisation des comptes. Seul endroit où un mot de passe en clair est contrôlé puis haché. */
@Service
public class CompteService {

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

    /** Crée le compte d'une personne ou d'un salarié : exactement un titulaire, qui n'a pas déjà un compte. */
    @Transactional
    public Compte creer(CompteDTO donnees) {
        boolean pourSalarie = donnees.matriculeSalarie() != null && !donnees.matriculeSalarie().isBlank();
        if ((donnees.idPersonne() != null) == pourSalarie) {
            throw new IllegalArgumentException("Le compte doit être lié à une personne ou à un salarié, pas aux deux");
        }
        String empreinte = hacher(donnees.motDePasse());
        Role role = donnees.role() != null ? donnees.role() : (pourSalarie ? Role.MECANICIEN : Role.ADHERENT);
        Compte compte = pourSalarie
                ? new Compte(donnees.identifiant(), empreinte, salarieService.trouver(donnees.matriculeSalarie()), role)
                : new Compte(donnees.identifiant(), empreinte, personneService.trouver(donnees.idPersonne()), role);
        verifierUnicite(compte);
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

    private void verifierUnicite(Compte compte) {
        if (repository.existsByIdentifiant(compte.getIdentifiant())) {
            throw new IllegalStateException("L'identifiant " + compte.getIdentifiant() + " est déjà utilisé");
        }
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
