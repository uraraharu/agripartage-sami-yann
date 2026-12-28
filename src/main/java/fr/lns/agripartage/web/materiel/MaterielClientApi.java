package fr.lns.agripartage.web.materiel;

import fr.lns.agripartage.api.materiel.CoutEntretienDTO;
import fr.lns.agripartage.api.materiel.EtatMateriel;
import fr.lns.agripartage.api.materiel.MaterielDTO;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

/**
 * Client HTTP de l'API du parc de matériel ({@code /api/materiels}).
 * S'appuie sur le {@link RestClient} commun du socle web (W1) : une réponse en erreur lève une
 * {@link fr.lns.agripartage.web.commun.ErreurApiException}.
 */
@Component
public class MaterielClientApi {

    static final String CHEMIN = "/api/materiels";
    private static final ParameterizedTypeReference<List<MaterielDTO>> LISTE_MATERIELS =
            new ParameterizedTypeReference<>() {};

    private final RestClient client;

    public MaterielClientApi(RestClient client) {
        this.client = client;
    }

    /** Tous les matériels, ou ceux de l'état indiqué s'il est renseigné. */
    public List<MaterielDTO> lister(EtatMateriel etat) {
        List<MaterielDTO> materiels = client.get()
                .uri(uri -> uri.path(CHEMIN).queryParamIfPresent("etat", Optional.ofNullable(etat)).build())
                .retrieve()
                .body(LISTE_MATERIELS);
        return materiels != null ? materiels : List.of();
    }

    public MaterielDTO trouver(String numInventaire) {
        return client.get().uri(CHEMIN + "/{num}", numInventaire).retrieve().body(MaterielDTO.class);
    }

    public MaterielDTO creer(MaterielDTO donnees) {
        return client.post().uri(CHEMIN)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(MaterielDTO.class);
    }

    public MaterielDTO modifier(String numInventaire, MaterielDTO donnees) {
        return client.put().uri(CHEMIN + "/{num}", numInventaire)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(MaterielDTO.class);
    }

    public MaterielDTO changerEtat(String numInventaire, EtatMateriel etat) {
        return client.put()
                .uri(uri -> uri.path(CHEMIN + "/{num}/etat").queryParam("etat", etat).build(numInventaire))
                .retrieve()
                .body(MaterielDTO.class);
    }

    public void supprimer(String numInventaire) {
        client.delete().uri(CHEMIN + "/{num}", numInventaire).retrieve().toBodilessEntity();
    }

    public CoutEntretienDTO coutEntretien(String numInventaire, int annee) {
        return client.get()
                .uri(uri -> uri.path(CHEMIN + "/{num}/cout-entretien").queryParam("annee", annee).build(numInventaire))
                .retrieve()
                .body(CoutEntretienDTO.class);
    }
}
