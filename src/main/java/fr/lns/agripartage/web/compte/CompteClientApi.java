package fr.lns.agripartage.web.compte;

import fr.lns.agripartage.api.compte.ChangementMotDePasseDTO;
import fr.lns.agripartage.api.compte.CompteDTO;
import fr.lns.agripartage.api.compte.ReinitialisationMotDePasseDTO;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Client HTTP des comptes ({@code /api/comptes}) : gestion par l'administrateur, mot de passe du compte connecté. */
@Component
public class CompteClientApi {

    static final String CHEMIN = "/api/comptes";
    static final String CHEMIN_MOT_DE_PASSE = CHEMIN + "/moi/mot-de-passe";
    private static final ParameterizedTypeReference<List<CompteDTO>> LISTE_COMPTES =
            new ParameterizedTypeReference<>() {};

    private final RestClient client;

    public CompteClientApi(RestClient client) {
        this.client = client;
    }

    public List<CompteDTO> lister() {
        List<CompteDTO> resultat = client.get().uri(CHEMIN).retrieve().body(LISTE_COMPTES);
        return resultat != null ? resultat : List.of();
    }

    public CompteDTO trouver(Integer id) {
        return client.get().uri(CHEMIN + "/{id}", id).retrieve().body(CompteDTO.class);
    }

    public void reinitialiserMotDePasse(Integer id, String nouveauMotDePasse) {
        client.put().uri(CHEMIN + "/{id}/mot-de-passe", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ReinitialisationMotDePasseDTO(nouveauMotDePasse))
                .retrieve()
                .toBodilessEntity();
    }

    public CompteDTO creer(CreationCompte donnees) {
        return client.post().uri(CHEMIN)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(CompteDTO.class);
    }

    public void changerMotDePasse(String motDePasseActuel, String nouveauMotDePasse) {
        client.put().uri(CHEMIN_MOT_DE_PASSE)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ChangementMotDePasseDTO(motDePasseActuel, nouveauMotDePasse))
                .retrieve()
                .toBodilessEntity();
    }
}
