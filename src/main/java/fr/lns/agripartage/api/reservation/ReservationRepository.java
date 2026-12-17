package fr.lns.agripartage.api.reservation;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Accès aux réservations de matériel, triées par ancienneté de demande (RG22). */
public interface ReservationRepository extends JpaRepository<Reservation, String> {

    @Override
    @EntityGraph(attributePaths = {"materiel", "demandeur"})
    List<Reservation> findAll(Sort sort);

    @EntityGraph(attributePaths = {"materiel", "demandeur"})
    List<Reservation> findByMaterielNumInventaireOrderByDateDemandeAsc(String numInventaire);

    @EntityGraph(attributePaths = {"materiel", "demandeur"})
    Optional<Reservation> findAvecDetailsByNumReservation(String numReservation);
}
