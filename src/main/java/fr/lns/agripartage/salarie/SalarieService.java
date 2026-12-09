package fr.lns.agripartage.salarie;

import fr.lns.agripartage.commun.Identifiants;
import fr.lns.agripartage.commun.RessourceIntrouvableException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Cas d'utilisation des salariés ; contrôle l'unicité du matricule (RG36). */
@Service
@Transactional(readOnly = true)
public class SalarieService {

    private final SalarieRepository repository;

    public SalarieService(SalarieRepository repository) {
        this.repository = repository;
    }

    public List<Salarie> lister() {
        return repository.findAll(Sort.by("nom", "prenom"));
    }

    public Salarie trouver(String matricule) {
        return repository.findById(matricule)
                .orElseThrow(() -> new RessourceIntrouvableException("Aucun salarié avec le matricule " + matricule));
    }

    @Transactional
    public Salarie creer(SalarieDTO donnees) {
        Salarie salarie = new Salarie(donnees.matricule(), donnees.nom(), donnees.prenom(), donnees.poste());
        salarie.setDateEmbauche(donnees.dateEmbauche());
        if (repository.existsById(salarie.getMatricule())) {
            throw new IllegalStateException("Un salarié avec le matricule " + salarie.getMatricule() + " existe déjà");
        }
        return repository.save(salarie);
    }

    /**
     * Le matricule de l'URL fait foi (RG36) ; {@code peutConduire} du DTO est ignoré (calculé).
     * En cas de donnée invalide, l'exception annule la transaction : rien n'est enregistré.
     */
    @Transactional
    public Salarie modifier(String matricule, SalarieDTO donnees) {
        Identifiants.verifierCoherence("Le matricule", matricule, donnees.matricule());
        Salarie salarie = trouver(matricule);
        salarie.setNom(donnees.nom());
        salarie.setPrenom(donnees.prenom());
        salarie.setPoste(donnees.poste());
        salarie.setDateEmbauche(donnees.dateEmbauche());
        return salarie;
    }

    @Transactional
    public void supprimer(String matricule) {
        repository.delete(trouver(matricule));
    }
}
