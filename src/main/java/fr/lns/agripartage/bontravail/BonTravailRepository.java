package fr.lns.agripartage.bontravail;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Accès aux bons de travail, avec leur matériel, leur rédacteur, leur réservation et leur chauffeur. */
public interface BonTravailRepository extends JpaRepository<BonTravail, String> {

    @Override
    @EntityGraph(attributePaths = {"materiel", "redacteur", "reservation", "chauffeur"})
    List<BonTravail> findAll(Sort sort);

    @EntityGraph(attributePaths = {"materiel", "redacteur", "reservation", "chauffeur"})
    List<BonTravail> findByMaterielNumInventaireOrderByDateBonAscNumBonAsc(String numInventaire);

    @EntityGraph(attributePaths = {"materiel", "redacteur", "reservation", "chauffeur"})
    Optional<BonTravail> findAvecDetailsByNumBon(String numBon);
}
