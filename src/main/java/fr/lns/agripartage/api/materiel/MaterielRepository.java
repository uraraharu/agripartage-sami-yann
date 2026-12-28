package fr.lns.agripartage.api.materiel;

import jakarta.persistence.QueryHint;
import org.hibernate.jpa.AvailableHints;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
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

    /**
     * RG10 : vrai si un autre automoteur que {@code numInventaire} porte déjà cette immatriculation.
     * Sans écriture préalable (flush {@code COMMIT}) : en modification, l'automoteur déjà modifié ne doit pas être
     * envoyé en base avant le contrôle, sinon un doublon déclencherait la contrainte unique au lieu du message RG10.
     */
    @QueryHints(@QueryHint(name = AvailableHints.HINT_FLUSH_MODE, value = "COMMIT"))
    @Query("select count(a) > 0 from Automoteur a "
            + "where a.immatriculation = :immatriculation and a.numInventaire <> :numInventaire")
    boolean immatriculationUtiliseeParUnAutre(@Param("immatriculation") String immatriculation,
                                              @Param("numInventaire") String numInventaire);
}
