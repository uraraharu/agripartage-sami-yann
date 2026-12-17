package fr.lns.agripartage.api.bontravail;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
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

    /** Bons non facturés d'une exploitation sur une période, triés par date puis numéro (RG45, RG46). */
    @EntityGraph(attributePaths = {"materiel", "redacteur", "reservation", "chauffeur"})
    List<BonTravail> findByRedacteurExploitationSiretAndDateBonBetweenAndFactureIsNullOrderByDateBonAscNumBonAsc(
            String siret, LocalDate debut, LocalDate fin);
}
