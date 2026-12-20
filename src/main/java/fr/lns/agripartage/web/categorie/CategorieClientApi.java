package fr.lns.agripartage.web.categorie;

import fr.lns.agripartage.api.categorie.CategorieDTO;
import fr.lns.agripartage.api.categorie.TarifDTO;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Client HTTP de l'API des catégories et de leurs tarifs annuels ({@code /api/categories}).
 * S'appuie sur le {@link RestClient} commun du socle web (W1) : une réponse en erreur lève une
 * {@link fr.lns.agripartage.web.commun.ErreurApiException}.
 */
@Component
public class CategorieClientApi {

    static final String CHEMIN = "/api/categories";
    private static final ParameterizedTypeReference<List<CategorieDTO>> LISTE_CATEGORIES =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<TarifDTO>> LISTE_TARIFS =
            new ParameterizedTypeReference<>() {};

    private final RestClient client;

    public CategorieClientApi(RestClient client) {
        this.client = client;
    }

    public List<CategorieDTO> lister() {
        List<CategorieDTO> categories = client.get().uri(CHEMIN).retrieve().body(LISTE_CATEGORIES);
        return categories != null ? categories : List.of();
    }

    public CategorieDTO trouver(Integer id) {
        return client.get().uri(CHEMIN + "/{id}", id).retrieve().body(CategorieDTO.class);
    }

    public CategorieDTO creer(CategorieDTO donnees) {
        return client.post().uri(CHEMIN)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(CategorieDTO.class);
    }

    public CategorieDTO modifier(Integer id, CategorieDTO donnees) {
        return client.put().uri(CHEMIN + "/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(CategorieDTO.class);
    }

    public void supprimer(Integer id) {
        client.delete().uri(CHEMIN + "/{id}", id).retrieve().toBodilessEntity();
    }

    // ---------- Tarifs annuels ----------

    public List<TarifDTO> listerTarifs(Integer id) {
        List<TarifDTO> tarifs = client.get().uri(CHEMIN + "/{id}/tarifs", id).retrieve().body(LISTE_TARIFS);
        return tarifs != null ? tarifs : List.of();
    }

    public TarifDTO ajouterTarif(Integer id, TarifDTO donnees) {
        return client.post().uri(CHEMIN + "/{id}/tarifs", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(TarifDTO.class);
    }

    public TarifDTO modifierTarif(Integer id, int annee, TarifDTO donnees) {
        return client.put().uri(CHEMIN + "/{id}/tarifs/{annee}", id, annee)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(TarifDTO.class);
    }
}
