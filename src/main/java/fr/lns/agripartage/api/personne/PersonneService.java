package fr.lns.agripartage.api.personne;

import fr.lns.agripartage.api.commun.Identifiants;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import fr.lns.agripartage.api.exploitation.Exploitation;
import fr.lns.agripartage.api.exploitation.ExploitationService;
import fr.lns.agripartage.api.securite.ControleAccesMetier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Cas d'utilisation des personnes : rattachement à une exploitation (RG4),
 * unicité du représentant par exploitation (RG5) et unicité de l'adresse mail.
 */
@Service
@Transactional(readOnly = true)
public class PersonneService {

    private final PersonneRepository repository;
    private final ExploitationService exploitationService;
    private final ControleAccesMetier controleAcces;

    public PersonneService(PersonneRepository repository, ExploitationService exploitationService) {
        this(repository, exploitationService, (ControleAccesMetier) null);
    }

    @Autowired
    PersonneService(PersonneRepository repository,
                    ExploitationService exploitationService,
                    ObjectProvider<ControleAccesMetier> accesProvider) {
        this(repository, exploitationService, accesProvider != null ? accesProvider.getIfAvailable() : null);
    }

    private PersonneService(PersonneRepository repository,
                            ExploitationService exploitationService,
                            ControleAccesMetier controleAcces) {
        this.repository = repository;
        this.exploitationService = exploitationService;
        this.controleAcces = controleAcces;
    }

    public List<Personne> lister() {
        List<Personne> personnes = repository.findAll(Sort.by("nom", "prenom"));
        if (controleAcces == null) {
            return personnes;
        }
        return personnes.stream()
                .filter(controleAcces::peutVoirPersonne)
                .toList();
    }

    public List<Personne> listerParExploitation(String siret) {
        exploitationService.trouver(siret);
        return repository.findByExploitationSiretOrderByNomAscPrenomAsc(siret);
    }

    public Personne trouver(Integer id) {
        Personne personne = repository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Aucune personne avec l'identifiant " + id));
        if (controleAcces != null) {
            controleAcces.verifierAccesPersonne(personne);
        }
        return personne;
    }

    /** L'identifiant éventuellement présent dans le DTO est ignoré : il est généré par la base. */
    @Transactional
    public Personne creer(PersonneDTO donnees) {
        Exploitation exploitation = chargerExploitation(donnees.siretExploitation());
        Personne personne = new Personne(donnees.nom(), donnees.prenom(), exploitation);
        appliquerChampsOptionnels(personne, donnees);
        verifierUnicites(personne, null);
        return repository.save(personne);
    }

    /**
     * L'identifiant de l'URL fait foi. En cas de donnée invalide ou de conflit d'unicité,
     * l'exception annule la transaction : rien n'est enregistré.
     */
    @Transactional
    public Personne modifier(Integer id, PersonneDTO donnees) {
        Identifiants.verifierCoherence("L'identifiant", id, donnees.id());
        Personne personne = trouver(id);
        Exploitation exploitation = chargerExploitation(donnees.siretExploitation());
        personne.setNom(donnees.nom());
        personne.setPrenom(donnees.prenom());
        if (!donnees.estRepresentant()) {
            personne.setEstRepresentant(false);
        }
        personne.setExploitation(exploitation);
        appliquerChampsOptionnels(personne, donnees);
        verifierUnicites(personne, id);
        return personne;
    }

    /** RG5 : désigne la personne comme unique représentante de son exploitation (remplace l'éventuel précédent). */
    @Transactional
    public Personne designerRepresentant(Integer id) {
        Personne personne = trouver(id);
        personne.getExploitation().designerRepresentant(personne);
        return personne;
    }

    @Transactional
    public void supprimer(Integer id) {
        repository.delete(trouver(id));
    }

    private Exploitation chargerExploitation(String siret) {
        if (siret == null || siret.isBlank()) {
            throw new IllegalArgumentException("Le SIRET de l'exploitation est obligatoire");
        }
        return exploitationService.trouver(siret.strip());
    }

    private static void appliquerChampsOptionnels(Personne personne, PersonneDTO donnees) {
        personne.setTelPortable(donnees.telPortable());
        personne.setEmail(donnees.email());
        personne.setEstRepresentant(donnees.estRepresentant());
    }

    private void verifierUnicites(Personne personne, Integer idExclu) {
        String email = personne.getEmail();
        if (email != null) {
            boolean emailUtilise = idExclu == null
                    ? repository.existsByEmailIgnoreCase(email)
                    : repository.existsByEmailIgnoreCaseAndIdNot(email, idExclu);
            if (emailUtilise) {
                throw new IllegalStateException("Une personne avec l'adresse mail « " + email + " » existe déjà");
            }
        }
        if (personne.isEstRepresentant()) {
            String siret = personne.getExploitation().getSiret();
            boolean representantExistant = idExclu == null
                    ? repository.existsByExploitationSiretAndEstRepresentantTrue(siret)
                    : repository.existsByExploitationSiretAndEstRepresentantTrueAndIdNot(siret, idExclu);
            if (representantExistant) {
                throw new IllegalStateException("L'exploitation " + siret + " a déjà un représentant (RG5)");
            }
        }
    }
}
