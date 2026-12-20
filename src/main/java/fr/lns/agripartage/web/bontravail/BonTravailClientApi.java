package fr.lns.agripartage.web.bontravail;

import fr.lns.agripartage.api.bontravail.BonTravailDTO;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

/**
 * Client HTTP de l'API des bons de travail ({@code /api/bons-travail}) : lecture, saisie après utilisation,
 * correction et suppression (W8). Utilisé aussi par le détail d'une facture (W9, méthode {@link #trouver}).
 * Une réponse en erreur lève une {@link fr.lns.agripartage.web.commun.ErreurApiException}.
 */
@Component
public class BonTravailClientApi {

    static final String CHEMIN = "/api/bons-travail";
    private static final ParameterizedTypeReference<List<BonTravailDTO>> LISTE_BONS =
            new ParameterizedTypeReference<>() {};

    private final RestClient client;

    public BonTravailClientApi(RestClient client) {
        this.client = client;
    }

    /** Tous les bons, ou ceux d'un matériel si {@code numInventaire} est renseigné, par date puis numéro. */
    public List<BonTravailDTO> lister(String numInventaire) {
        Optional<String> filtre = Optional.ofNullable(numInventaire).filter(valeur -> !valeur.isBlank());
        List<BonTravailDTO> bons = client.get()
                .uri(uri -> uri.path(CHEMIN).queryParamIfPresent("numInventaire", filtre).build())
                .retrieve()
                .body(LISTE_BONS);
        return bons != null ? bons : List.of();
    }

    public BonTravailDTO trouver(String numBon) {
        return client.get().uri(CHEMIN + "/{numBon}", numBon).retrieve().body(BonTravailDTO.class);
    }

    public BonTravailDTO creer(BonTravailDTO donnees) {
        return client.post().uri(CHEMIN)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(BonTravailDTO.class);
    }

    public BonTravailDTO modifier(String numBon, BonTravailDTO donnees) {
        return client.put().uri(CHEMIN + "/{numBon}", numBon)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(BonTravailDTO.class);
    }

    public void supprimer(String numBon) {
        client.delete().uri(CHEMIN + "/{numBon}", numBon).retrieve().toBodilessEntity();
    }
}
