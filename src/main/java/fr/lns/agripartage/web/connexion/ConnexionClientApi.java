package fr.lns.agripartage.web.connexion;

import fr.lns.agripartage.api.connexion.DemandeConnexionDTO;
import fr.lns.agripartage.api.connexion.JetonDTO;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Client HTTP de la connexion à l'API ({@code POST /api/connexion}). */
@Component
public class ConnexionClientApi {

    static final String CHEMIN = "/api/connexion";
    static final String ENTETE_IP_CLIENT = "X-Forwarded-For";

    private final RestClient client;

    public ConnexionClientApi(RestClient client) {
        this.client = client;
    }

    public JetonDTO connecter(String identifiant, String motDePasse) {
        return connecter(identifiant, motDePasse, null);
    }

    /**
     * Transmet l'adresse IP réelle du visiteur à l'API afin que la limite d'essais (S4) compte par couple
     * (identifiant, IP) et non sur l'adresse locale du serveur web.
     */
    public JetonDTO connecter(String identifiant, String motDePasse, String adresseIp) {
        RestClient.RequestBodySpec requete = client.post().uri(CHEMIN)
                .contentType(MediaType.APPLICATION_JSON);
        if (adresseIp != null && !adresseIp.isBlank()) {
            requete = requete.header(ENTETE_IP_CLIENT, adresseIp);
        }
        return requete
                .body(new DemandeConnexionDTO(identifiant, motDePasse))
                .retrieve()
                .body(JetonDTO.class);
    }
}
