package fr.lns.agripartage.facture;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/** Accès aux factures ; contrôle de l'unicité exploitation + mois (RG45). */
public interface FactureRepository extends JpaRepository<Facture, String> {

    boolean existsByExploitationSiretAndMoisFacture(String siret, YearMonth moisFacture);

    @Override
    @EntityGraph(attributePaths = {"exploitation"})
    List<Facture> findAll(Sort sort);

    @EntityGraph(attributePaths = {"exploitation"})
    List<Facture> findByExploitationSiretOrderByMoisFactureAsc(String siret);

    @EntityGraph(attributePaths = {"exploitation"})
    Optional<Facture> findAvecDetailsByNumFacture(String numFacture);
}
