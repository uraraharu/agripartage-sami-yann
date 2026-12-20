package fr.lns.agripartage.api.materiel;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** Accès aux matériels de la CUMA, identifiés par leur numéro d'inventaire (RG7). */
public interface MaterielRepository extends JpaRepository<Materiel, String> {

    /** Tous les matériels, avec leur catégorie et leur responsable (une seule requête). */
    @Override
    @EntityGraph(attributePaths = {"categorie", "responsable"})
    List<Materiel> findAll(Sort sort);

    @EntityGraph(attributePaths = {"categorie", "responsable"})
    List<Materiel> findByEtat(EtatMateriel etat, Sort sort);

    /** RG10 : vrai si un autre automoteur que {@code numInventaire} porte déjà cette immatriculation. */
    @Query("select count(a) > 0 from Automoteur a "
            + "where a.immatriculation = :immatriculation and a.numInventaire <> :numInventaire")
    boolean immatriculationUtiliseeParUnAutre(@Param("immatriculation") String immatriculation,
                                              @Param("numInventaire") String numInventaire);
}
