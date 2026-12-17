package fr.lns.agripartage.api.intervention;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Accès aux interventions d'atelier, avec leur matériel, leur salarié, leur bon et leurs pièces utilisées. */
public interface InterventionRepository extends JpaRepository<Intervention, String> {

    @Override
    @EntityGraph(attributePaths = {"materiel", "salarie", "bonTravail", "utilisationsPieces", "utilisationsPieces.piece"})
    List<Intervention> findAll(Sort sort);

    @EntityGraph(attributePaths = {"materiel", "salarie", "bonTravail", "utilisationsPieces", "utilisationsPieces.piece"})
    List<Intervention> findByMaterielNumInventaireOrderByDateInterventionAscNumFicheAtelierAsc(String numInventaire);

    @EntityGraph(attributePaths = {"materiel", "salarie", "bonTravail", "utilisationsPieces", "utilisationsPieces.piece"})
    List<Intervention> findByBonTravailNumBonOrderByDateInterventionAscNumFicheAtelierAsc(String numBon);

    @EntityGraph(attributePaths = {"materiel", "salarie", "bonTravail", "utilisationsPieces", "utilisationsPieces.piece"})
    Optional<Intervention> findAvecDetailsByNumFicheAtelier(String numFicheAtelier);
}
