package fr.lns.agripartage.api.salarie;

import fr.lns.agripartage.api.commun.Identifiants;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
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

    public List<TauxHoraire> listerTauxHoraires(String matricule) {
        return trouver(matricule).getTauxHoraires();
    }

    public TauxHoraire trouverTauxHoraire(String matricule, int annee) {
        return trouver(matricule).getTauxHoraires().stream()
                .filter(taux -> taux.getAnnee() == annee)
                .findFirst()
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Aucun taux horaire pour le salarié « " + matricule + " » en " + annee));
    }

    @Transactional
    public TauxHoraire ajouterTauxHoraire(String matricule, TauxHoraireDTO donnees) {
        if (donnees.annee() == null) {
            throw new IllegalArgumentException("L'année du taux horaire est obligatoire");
        }
        Salarie salarie = trouver(matricule);
        return salarie.ajouterTauxHoraire(donnees.annee(), donnees.tauxHoraire());
    }

    @Transactional
    public TauxHoraire modifierTauxHoraire(String matricule, int annee, TauxHoraireDTO donnees) {
        Identifiants.verifierCoherence("L'année", annee, donnees.annee());
        TauxHoraire taux = trouverTauxHoraire(matricule, annee);
        taux.setTauxHoraire(donnees.tauxHoraire());
        return taux;
    }
}
