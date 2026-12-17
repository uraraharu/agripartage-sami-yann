package fr.lns.agripartage.api.facture;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/** Accès aux factures ; contrôle de l'unicité exploitation + mois (RG45). */
public interface FactureRepository extends JpaRepository<Facture, String> {

    boolean existsByExploitationSiretAndMoisFacture(String siret, YearMonth moisFacture);

    /** Dernière facture dont le numéro commence par le préfixe (ex. « 2026- ») : base de la numérotation (RG48). */
    Optional<Facture> findTopByNumFactureStartingWithOrderByNumFactureDesc(String prefixe);

    @Override
    @EntityGraph(attributePaths = {"exploitation"})
    List<Facture> findAll(Sort sort);

    @EntityGraph(attributePaths = {"exploitation"})
    List<Facture> findByExploitationSiretOrderByMoisFactureAsc(String siret);

    @EntityGraph(attributePaths = {"exploitation"})
    Optional<Facture> findAvecDetailsByNumFacture(String numFacture);
}
