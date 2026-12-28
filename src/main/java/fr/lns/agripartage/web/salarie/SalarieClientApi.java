package fr.lns.agripartage.web.salarie;

import fr.lns.agripartage.api.salarie.SalarieDTO;
import fr.lns.agripartage.api.salarie.TauxHoraireDTO;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Client HTTP de l'API REST des salariés et de leurs taux horaires annuels ({@code /api/salaries}). */
@Component
public class SalarieClientApi {

    static final String CHEMIN = "/api/salaries";
    private static final ParameterizedTypeReference<List<SalarieDTO>> LISTE_SALARIES =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<TauxHoraireDTO>> LISTE_TAUX =
            new ParameterizedTypeReference<>() {};

    private final RestClient clientApi;

    public SalarieClientApi(RestClient clientApi) {
        this.clientApi = clientApi;
    }

    public List<SalarieDTO> lister() {
        List<SalarieDTO> resultat = clientApi.get()
                .uri(CHEMIN)
                .retrieve()
                .body(LISTE_SALARIES);
        return resultat != null ? resultat : List.of();
    }

    public SalarieDTO trouver(String matricule) {
        return clientApi.get()
                .uri(CHEMIN + "/{matricule}", matricule)
                .retrieve()
                .body(SalarieDTO.class);
    }

    public SalarieDTO creer(SalarieDTO donnees) {
        return clientApi.post()
                .uri(CHEMIN)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(SalarieDTO.class);
    }

    public SalarieDTO modifier(String matricule, SalarieDTO donnees) {
        return clientApi.put()
                .uri(CHEMIN + "/{matricule}", matricule)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(SalarieDTO.class);
    }

    public void supprimer(String matricule) {
        clientApi.delete()
                .uri(CHEMIN + "/{matricule}", matricule)
                .retrieve()
                .toBodilessEntity();
    }

    public List<TauxHoraireDTO> listerTauxHoraires(String matricule) {
        List<TauxHoraireDTO> resultat = clientApi.get()
                .uri(CHEMIN + "/{matricule}/taux", matricule)
                .retrieve()
                .body(LISTE_TAUX);
        return resultat != null ? resultat : List.of();
    }

    public TauxHoraireDTO trouverTauxHoraire(String matricule, int annee) {
        return clientApi.get()
                .uri(CHEMIN + "/{matricule}/taux/{annee}", matricule, annee)
                .retrieve()
                .body(TauxHoraireDTO.class);
    }

    public TauxHoraireDTO ajouterTauxHoraire(String matricule, TauxHoraireDTO donnees) {
        return clientApi.post()
                .uri(CHEMIN + "/{matricule}/taux", matricule)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(TauxHoraireDTO.class);
    }

    public TauxHoraireDTO modifierTauxHoraire(String matricule, int annee, TauxHoraireDTO donnees) {
        return clientApi.put()
                .uri(CHEMIN + "/{matricule}/taux/{annee}", matricule, annee)
                .contentType(MediaType.APPLICATION_JSON)
                .body(donnees)
                .retrieve()
                .body(TauxHoraireDTO.class);
    }
}
