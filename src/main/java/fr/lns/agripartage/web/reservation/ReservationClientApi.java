package fr.lns.agripartage.web.reservation;

import fr.lns.agripartage.api.reservation.ReservationDTO;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Client HTTP de l'API REST des réservations ({@code /api/reservations}).
 * S'appuie sur le {@link RestClient} commun configuré par W1 (URL configurable et erreurs traduites).
 */
@Component
public class ReservationClientApi {

    static final String CHEMIN = "/api/reservations";
    private static final ParameterizedTypeReference<List<ReservationDTO>> LISTE_RESERVATIONS =
            new ParameterizedTypeReference<>() {};

    private final RestClient clientApi;

    public ReservationClientApi(RestClient clientApi) {
        this.clientApi = clientApi;
    }

    public List<ReservationDTO> lister() {
        List<ReservationDTO> resultat = clientApi.get()
                .uri(CHEMIN)
                .retrieve()
                .body(LISTE_RESERVATIONS);
        return resultat != null ? resultat : List.of();
    }

    public List<ReservationDTO> listerParMateriel(String numInventaire) {
        List<ReservationDTO> resultat = clientApi.get()
                .uri(uriBuilder -> uriBuilder.path(CHEMIN)
                        .queryParam("numInventaire", numInventaire)
                        .build())
                .retrieve()
                .body(LISTE_RESERVATIONS);
        return resultat != null ? resultat : List.of();
    }

    public ReservationDTO trouver(String numReservation) {
        return clientApi.get()
                .uri(CHEMIN + "/{numReservation}", numReservation)
                .retrieve()
                .body(ReservationDTO.class);
    }

    public ReservationDTO creer(ReservationDTO donnees) {
        return clientApi.post()
                .uri(CHEMIN)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(ReservationDTO.class);
    }

    public ReservationDTO modifier(String numReservation, ReservationDTO donnees) {
        return clientApi.put()
                .uri(CHEMIN + "/{numReservation}", numReservation)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(ReservationDTO.class);
    }

    public ReservationDTO confirmer(String numReservation, Integer idConfirmateur) {
        return clientApi.put()
                .uri(uriBuilder -> uriBuilder.path(CHEMIN + "/{numReservation}/confirmer")
                        .queryParam("idConfirmateur", idConfirmateur)
                        .build(numReservation))
                .retrieve()
                .body(ReservationDTO.class);
    }

    public ReservationDTO annuler(String numReservation) {
        return clientApi.put()
                .uri(CHEMIN + "/{numReservation}/annuler", numReservation)
                .retrieve()
                .body(ReservationDTO.class);
    }

    public void supprimer(String numReservation) {
        clientApi.delete()
                .uri(CHEMIN + "/{numReservation}", numReservation)
                .retrieve()
                .toBodilessEntity();
    }
}
