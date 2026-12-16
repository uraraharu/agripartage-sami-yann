package fr.lns.agripartage.facture;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

/**
 * API REST des factures. Aucune règle métier ici : tout passe par {@link FactureService}.
 * Le statut renvoyé (émise, payée, en retard) est calculé à la date du jour (RG50).
 */
@RestController
@RequestMapping(FactureController.CHEMIN)
public class FactureController {

    static final String CHEMIN = "/api/factures";

    private final FactureService service;

    public FactureController(FactureService service) {
        this.service = service;
    }

    @GetMapping
    public List<FactureDTO> lister(@RequestParam(required = false) String siret) {
        List<Facture> factures = (siret != null && !siret.isBlank())
                ? service.listerParExploitation(siret)
                : service.lister();
        LocalDate aujourdhui = LocalDate.now();
        return factures.stream().map(facture -> FactureDTO.depuis(facture, aujourdhui)).toList();
    }

    @GetMapping("/{numFacture}")
    public FactureDTO trouver(@PathVariable String numFacture) {
        return FactureDTO.depuis(service.trouver(numFacture), LocalDate.now());
    }

    @PostMapping
    public ResponseEntity<FactureDTO> creer(@RequestBody FactureDTO donnees) {
        Facture facture = service.creer(donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + facture.getNumFacture()))
                .body(FactureDTO.depuis(facture, LocalDate.now()));
    }

    @PutMapping("/{numFacture}/paiement")
    public FactureDTO enregistrerPaiement(@PathVariable String numFacture,
                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                          LocalDate datePaiement) {
        return FactureDTO.depuis(service.enregistrerPaiement(numFacture, datePaiement), LocalDate.now());
    }

    @DeleteMapping("/{numFacture}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable String numFacture) {
        service.supprimer(numFacture);
    }
}
