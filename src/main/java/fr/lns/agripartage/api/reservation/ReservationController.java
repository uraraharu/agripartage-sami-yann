package fr.lns.agripartage.api.reservation;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** API REST des réservations de matériel. Aucune règle métier ici : tout passe par {@link ReservationService}. */
@RestController
@RequestMapping(ReservationController.CHEMIN)
public class ReservationController {

    static final String CHEMIN = "/api/reservations";

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @GetMapping
    public List<ReservationDTO> lister(@RequestParam(required = false) String numInventaire) {
        List<Reservation> reservations = (numInventaire != null && !numInventaire.isBlank())
                ? service.listerParMateriel(numInventaire.strip())
                : service.lister();
        return reservations.stream().map(ReservationDTO::depuis).toList();
    }

    @GetMapping("/{numReservation}")
    public ReservationDTO trouver(@PathVariable String numReservation) {
        return ReservationDTO.depuis(service.trouver(numReservation));
    }

    @PostMapping
    public ResponseEntity<ReservationDTO> creer(@RequestBody ReservationDTO donnees) {
        Reservation reservation = service.creer(donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + reservation.getNumReservation()))
                .body(ReservationDTO.depuis(reservation));
    }

    @PutMapping("/{numReservation}")
    public ReservationDTO modifier(@PathVariable String numReservation, @RequestBody ReservationDTO donnees) {
        return ReservationDTO.depuis(service.modifier(numReservation, donnees));
    }

    @PutMapping("/{numReservation}/confirmer")
    public ReservationDTO confirmer(@PathVariable String numReservation,
                                    @RequestParam(required = false) Integer idConfirmateur) {
        return ReservationDTO.depuis(service.confirmer(numReservation, idConfirmateur));
    }

    @PutMapping("/{numReservation}/annuler")
    public ReservationDTO annuler(@PathVariable String numReservation) {
        return ReservationDTO.depuis(service.annuler(numReservation));
    }

    @DeleteMapping("/{numReservation}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable String numReservation) {
        service.supprimer(numReservation);
    }
}
