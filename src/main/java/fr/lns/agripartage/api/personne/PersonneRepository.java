package fr.lns.agripartage.api.personne;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Accès aux personnes adhérentes de la CUMA. */
public interface PersonneRepository extends JpaRepository<Personne, Integer> {

    boolean existsByEmailIgnoreCase(String email);

    /** Vrai si une autre personne que celle d'identifiant {@code id} utilise déjà cette adresse mail. */
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Integer id);

    boolean existsByExploitationSiretAndEstRepresentantTrue(String siret);

    /** Vrai si une autre personne de la même exploitation est déjà représentante (RG5). */
    boolean existsByExploitationSiretAndEstRepresentantTrueAndIdNot(String siret, Integer id);

    List<Personne> findByExploitationSiretOrderByNomAscPrenomAsc(String siret);
}
