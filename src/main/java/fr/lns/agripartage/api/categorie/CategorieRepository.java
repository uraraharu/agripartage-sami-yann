package fr.lns.agripartage.api.categorie;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux catégories de matériel. */
public interface CategorieRepository extends JpaRepository<Categorie, Integer> {

    boolean existsByLibelle(String libelle);

    /** Vrai si une autre catégorie que celle d'identifiant {@code id} porte déjà ce libellé. */
    boolean existsByLibelleAndIdNot(String libelle, Integer id);
}
