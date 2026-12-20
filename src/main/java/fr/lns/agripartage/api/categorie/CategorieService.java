package fr.lns.agripartage.api.categorie;

import fr.lns.agripartage.api.commun.Identifiants;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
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

    /** L'identifiant éventuellement présent dans le DTO est ignoré : il est généré par la base. */
    @Transactional
    public Categorie creer(CategorieDTO donnees) {
        Categorie categorie = new Categorie(donnees.libelle(), donnees.uniteFacturation());
        if (repository.existsByLibelle(categorie.getLibelle())) {
            throw libelleDejaUtilise(categorie.getLibelle());
        }
        return repository.save(categorie);
    }

    /**
     * Seul le libellé est modifiable. L'identifiant de l'URL fait foi et l'unité de facturation
     * ne peut pas changer (RG17). Le libellé est validé (et nettoyé) par l'entité avant le contrôle d'unicité.
     */
    @Transactional
    public Categorie modifier(Integer id, CategorieDTO donnees) {
        Identifiants.verifierCoherence("L'identifiant", id, donnees.id());
        Categorie categorie = trouver(id);
        verifierUniteInchangee(categorie, donnees.uniteFacturation());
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

    // ---------- Tarifs annuels (RG16 à RG19) ----------

    /** Tarifs de la catégorie, du plus ancien au plus récent (RG19 : les anciens tarifs sont conservés). */
    public List<Tarif> listerTarifs(Integer id) {
        return trouver(id).getTarifs();
    }

    public Tarif trouverTarif(Integer id, int annee) {
        return trouver(id).getTarifs().stream()
                .filter(tarif -> tarif.getAnnee() == annee)
                .findFirst()
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Aucun tarif pour la catégorie " + id + " en " + annee));
    }

    /**
     * Enregistre le tarif voté pour une année (RG18). Une année déjà tarifée est refusée par l'entité (409).
     *
     * @throws IllegalArgumentException si l'année est absente, ou si l'année ou le prix est invalide
     */
    @Transactional
    public Tarif ajouterTarif(Integer id, TarifDTO donnees) {
        if (donnees.annee() == null) {
            throw new IllegalArgumentException("L'année du tarif est obligatoire");
        }
        return trouver(id).ajouterTarif(donnees.annee(), donnees.prixUnitaire());
    }

    /** Corrige le prix d'un tarif existant ; l'année de l'URL fait foi (la catégorie et l'année sont figées). */
    @Transactional
    public Tarif modifierTarif(Integer id, int annee, TarifDTO donnees) {
        Identifiants.verifierCoherence("L'année", annee, donnees.annee());
        Tarif tarif = trouverTarif(id, annee);
        tarif.setPrixUnitaire(donnees.prixUnitaire());
        return tarif;
    }

    private static void verifierUniteInchangee(Categorie categorie, UniteFacturation demandee) {
        if (demandee != null && demandee != categorie.getUniteFacturation()) {
            throw new IllegalStateException("L'unité de facturation d'une catégorie ne peut pas être modifiée (RG17)");
        }
    }

    private static IllegalStateException libelleDejaUtilise(String libelle) {
        return new IllegalStateException("Une catégorie nommée « " + libelle + " » existe déjà");
    }
}
