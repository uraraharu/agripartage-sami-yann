package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.api.compte.ChangementMotDePasseDTO;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Client HTTP du compte connecté ({@code PUT /api/comptes/moi/mot-de-passe}, tâche S4). */
@Component
public class CompteClientApi {

    static final String CHEMIN_MOT_DE_PASSE = "/api/comptes/moi/mot-de-passe";

    private final RestClient client;

    public CompteClientApi(RestClient client) {
        this.client = client;
    }

    public void changerMotDePasse(String motDePasseActuel, String nouveauMotDePasse) {
        client.put().uri(CHEMIN_MOT_DE_PASSE)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ChangementMotDePasseDTO(motDePasseActuel, nouveauMotDePasse))
                .retrieve()
                .toBodilessEntity();
    }
}
