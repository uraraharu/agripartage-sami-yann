package fr.lns.agripartage.web.facture;

import fr.lns.agripartage.api.facture.FactureDTO;
import fr.lns.agripartage.api.facture.StatutFacture;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/**
 * Client HTTP de l'API des factures ({@code /api/factures}). Une réponse en erreur lève une
 * {@link fr.lns.agripartage.web.commun.ErreurApiException} (client commun du socle web).
 */
@Component
public class FactureClientApi {

    static final String CHEMIN = "/api/factures";
    private static final ParameterizedTypeReference<List<FactureDTO>> LISTE = new ParameterizedTypeReference<>() {
    };

    private final RestClient client;

    public FactureClientApi(RestClient client) {
        this.client = client;
    }

    /** Toutes les factures, ou celles d'une exploitation si {@code siret} est renseigné. */
    public List<FactureDTO> lister(String siret) {
        Optional<String> filtre = Optional.ofNullable(siret).filter(valeur -> !valeur.isBlank());
        List<FactureDTO> factures = client.get()
                .uri(uri -> uri.path(CHEMIN).queryParamIfPresent("siret", filtre).build())
                .retrieve()
                .body(LISTE);
        return factures == null ? List.of() : factures;
    }

    /** Factures non payées après leur échéance (RG50), d'après le statut calculé par l'API au jour de l'appel. */
    public List<FactureDTO> listerEnRetard() {
        return lister(null).stream().filter(facture -> facture.statut() == StatutFacture.EN_RETARD).toList();
    }

    public FactureDTO trouver(String numFacture) {
        return client.get().uri(CHEMIN + "/{numFacture}", numFacture).retrieve().body(FactureDTO.class);
    }

    /**
     * Génère la facture du mois d'une exploitation (RG45, RG47, RG48).
     *
     * @param dateEmission facultative : l'API prend la date du jour si elle est absente
     */
    public FactureDTO generer(String siret, YearMonth mois, LocalDate dateEmission) {
        return client.post()
                .uri(uri -> uri.path(CHEMIN + "/generation")
                        .queryParam("siret", siret)
                        .queryParam("mois", mois)
                        .queryParamIfPresent("dateEmission", Optional.ofNullable(dateEmission))
                        .build())
                .retrieve()
                .body(FactureDTO.class);
    }

    /** Enregistre le paiement d'une facture (RG52). */
    public FactureDTO enregistrerPaiement(String numFacture, LocalDate datePaiement) {
        return client.put()
                .uri(uri -> uri.path(CHEMIN + "/{numFacture}/paiement")
                        .queryParam("datePaiement", datePaiement)
                        .build(numFacture))
                .retrieve()
                .body(FactureDTO.class);
    }
}
