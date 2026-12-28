package fr.lns.agripartage.web.atelier;

import fr.lns.agripartage.api.piece.PieceDTO;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

/** Client HTTP vers l'API REST du catalogue et du stock de pièces d'atelier. */
@Component
public class PieceClientApi {

    private static final String CHEMIN = "/api/pieces";
    private static final ParameterizedTypeReference<List<PieceDTO>> LISTE_PIECES =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;

    public PieceClientApi(RestClient restClient) {
        this.restClient = restClient;
    }

    /** Liste toutes les pièces du catalogue atelier. */
    public List<PieceDTO> lister() {
        List<PieceDTO> resultat = restClient.get()
                .uri(CHEMIN)
                .retrieve()
                .body(LISTE_PIECES);
        return resultat != null ? resultat : List.of();
    }

    /** Charge une pièce par sa référence fournisseur. */
    public PieceDTO trouver(String refFournisseur) {
        return restClient.get()
                .uri(CHEMIN + "/{refFournisseur}", refFournisseur)
                .retrieve()
                .body(PieceDTO.class);
    }

    /** Crée une nouvelle pièce dans le catalogue. */
    public PieceDTO creer(PieceDTO donnees) {
        return restClient.post()
                .uri(CHEMIN)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(PieceDTO.class);
    }

    /** Met à jour les informations et le stock d'une pièce. */
    public PieceDTO modifier(String refFournisseur, PieceDTO donnees) {
        return restClient.put()
                .uri(CHEMIN + "/{refFournisseur}", refFournisseur)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(PieceDTO.class);
    }

    /** Réapprovisionne le stock d'une pièce d'une quantité donnée. */
    public PieceDTO reapprovisionner(String refFournisseur, Integer quantite) {
        return restClient.put()
                .uri(uriBuilder -> uriBuilder
                        .path(CHEMIN + "/{refFournisseur}/reapprovisionner")
                        .queryParamIfPresent("quantite", Optional.ofNullable(quantite))
                        .build(refFournisseur))
                .retrieve()
                .body(PieceDTO.class);
    }

    /** Supprime une pièce du catalogue. */
    public void supprimer(String refFournisseur) {
        restClient.delete()
                .uri(CHEMIN + "/{refFournisseur}", refFournisseur)
                .retrieve()
                .toBodilessEntity();
    }
}
