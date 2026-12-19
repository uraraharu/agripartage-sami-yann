package fr.lns.agripartage.web.bontravail;

import fr.lns.agripartage.api.bontravail.BonTravailDTO;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Client HTTP de l'API des bons de travail ({@code /api/bons-travail}).
 * Pour l'instant limité à la lecture d'un bon, utilisée par le détail d'une facture (W9) ; les écrans
 * Bons de travail (W8) le compléteront.
 */
@Component
public class BonTravailClientApi {

    static final String CHEMIN = "/api/bons-travail";

    private final RestClient client;

    public BonTravailClientApi(RestClient client) {
        this.client = client;
    }

    public BonTravailDTO trouver(String numBon) {
        return client.get().uri(CHEMIN + "/{numBon}", numBon).retrieve().body(BonTravailDTO.class);
    }
}
