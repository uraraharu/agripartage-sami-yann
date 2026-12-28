package fr.lns.agripartage.web.atelier;

import fr.lns.agripartage.api.intervention.InterventionDTO;
import fr.lns.agripartage.api.intervention.UtilisationPieceDTO;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Client HTTP vers l'API REST des interventions d'atelier et de leurs pièces utilisées. */
@Component
public class InterventionClientApi {

    private static final String CHEMIN = "/api/interventions";
    private static final ParameterizedTypeReference<List<InterventionDTO>> LISTE_INTERVENTIONS =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<UtilisationPieceDTO>> LISTE_PIECES =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;

    public InterventionClientApi(RestClient restClient) {
        this.restClient = restClient;
    }

    /** Liste les interventions, éventuellement filtrées sur un numéro d'inventaire de matériel. */
    public List<InterventionDTO> lister(String numInventaire) {
        List<InterventionDTO> resultat = restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path(CHEMIN);
                    if (numInventaire != null && !numInventaire.isBlank()) {
                        uriBuilder.queryParam("numInventaire", numInventaire.trim());
                    }
                    return uriBuilder.build();
                })
                .retrieve()
                .body(LISTE_INTERVENTIONS);
        return resultat != null ? resultat : List.of();
    }

    /** Charge le détail d'une intervention par son numéro de fiche atelier. */
    public InterventionDTO trouver(String numFicheAtelier) {
        return restClient.get()
                .uri(CHEMIN + "/{numFicheAtelier}", numFicheAtelier)
                .retrieve()
                .body(InterventionDTO.class);
    }

    /** Enregistre une nouvelle intervention d'atelier. */
    public InterventionDTO creer(InterventionDTO donnees) {
        return restClient.post()
                .uri(CHEMIN)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(InterventionDTO.class);
    }

    /** Met à jour une intervention existante. */
    public InterventionDTO modifier(String numFicheAtelier, InterventionDTO donnees) {
        return restClient.put()
                .uri(CHEMIN + "/{numFicheAtelier}", numFicheAtelier)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(InterventionDTO.class);
    }

    /** Supprime une intervention d'atelier. */
    public void supprimer(String numFicheAtelier) {
        restClient.delete()
                .uri(CHEMIN + "/{numFicheAtelier}", numFicheAtelier)
                .retrieve()
                .toBodilessEntity();
    }

    /** Liste les pièces consommées par une intervention. */
    public List<UtilisationPieceDTO> listerPieces(String numFicheAtelier) {
        List<UtilisationPieceDTO> resultat = restClient.get()
                .uri(CHEMIN + "/{numFicheAtelier}/pieces", numFicheAtelier)
                .retrieve()
                .body(LISTE_PIECES);
        return resultat != null ? resultat : List.of();
    }

    /** Ajoute une pièce consommée à une intervention (décrémente le stock). */
    public UtilisationPieceDTO ajouterPiece(String numFicheAtelier, UtilisationPieceDTO donnees) {
        return restClient.post()
                .uri(CHEMIN + "/{numFicheAtelier}/pieces", numFicheAtelier)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(UtilisationPieceDTO.class);
    }

    /** Modifie la quantité consommée d'une pièce sur une intervention. */
    public UtilisationPieceDTO modifierQuantitePiece(String numFicheAtelier,
                                                     String refFournisseur,
                                                     UtilisationPieceDTO donnees) {
        return restClient.put()
                .uri(CHEMIN + "/{numFicheAtelier}/pieces/{refFournisseur}", numFicheAtelier, refFournisseur)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(UtilisationPieceDTO.class);
    }

    /** Retire une pièce d'une intervention (restitue le stock). */
    public void retirerPiece(String numFicheAtelier, String refFournisseur) {
        restClient.delete()
                .uri(CHEMIN + "/{numFicheAtelier}/pieces/{refFournisseur}", numFicheAtelier, refFournisseur)
                .retrieve()
                .toBodilessEntity();
    }
}
