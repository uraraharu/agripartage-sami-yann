package fr.lns.agripartage.api.compte;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Accès aux comptes, toujours chargés avec leur titulaire (lu hors transaction par le DTO et le jeton). */
public interface CompteRepository extends JpaRepository<Compte, Integer> {

    @EntityGraph(attributePaths = {"personne", "salarie"})
    Optional<Compte> findByIdentifiant(String identifiant);

    @EntityGraph(attributePaths = {"personne", "salarie"})
    Optional<Compte> findAvecTitulaireById(Integer id);

    @EntityGraph(attributePaths = {"personne", "salarie"})
    List<Compte> findAllByOrderByIdentifiant();

    boolean existsByIdentifiant(String identifiant);

    boolean existsByPersonneId(Integer idPersonne);

    boolean existsBySalarieMatricule(String matricule);
}
