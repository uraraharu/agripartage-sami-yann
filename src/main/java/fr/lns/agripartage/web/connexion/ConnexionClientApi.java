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

    private final RestClient client;

    public ConnexionClientApi(RestClient client) {
        this.client = client;
    }

    public JetonDTO connecter(String identifiant, String motDePasse) {
        return client.post().uri(CHEMIN)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new DemandeConnexionDTO(identifiant, motDePasse))
                .retrieve()
                .body(JetonDTO.class);
    }
}
