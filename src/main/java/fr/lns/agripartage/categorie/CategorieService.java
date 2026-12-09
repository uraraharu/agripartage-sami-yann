package fr.lns.agripartage.categorie;

import fr.lns.agripartage.commun.RessourceIntrouvableException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Cas d'utilisation des catégories ; contrôle l'unicité du libellé avant enregistrement. */
@Service
@Transactional(readOnly = true)
public class CategorieService {

    private final CategorieRepository repository;

    public CategorieService(CategorieRepository repository) {
        this.repository = repository;
    }

    public List<Categorie> lister() {
        return repository.findAll(Sort.by("libelle"));
    }

    public Categorie trouver(Integer id) {
        return repository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Aucune catégorie avec l'identifiant " + id));
    }

    @Transactional
    public Categorie creer(CategorieCreation donnees) {
        Categorie categorie = new Categorie(donnees.libelle(), donnees.uniteFacturation());
        if (repository.existsByLibelle(categorie.getLibelle())) {
            throw libelleDejaUtilise(categorie.getLibelle());
        }
        return repository.save(categorie);
    }

    /** Le libellé est validé (et nettoyé) par l'entité avant le contrôle d'unicité. */
    @Transactional
    public Categorie modifier(Integer id, CategorieModification donnees) {
        Categorie categorie = trouver(id);
        categorie.setLibelle(donnees.libelle());
        if (repository.existsByLibelleAndIdNot(categorie.getLibelle(), id)) {
            throw libelleDejaUtilise(categorie.getLibelle());
        }
        return categorie;
    }

    @Transactional
    public void supprimer(Integer id) {
        repository.delete(trouver(id));
    }

    private static IllegalStateException libelleDejaUtilise(String libelle) {
        return new IllegalStateException("Une catégorie nommée « " + libelle + " » existe déjà");
    }
}
