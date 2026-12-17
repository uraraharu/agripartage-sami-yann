package fr.lns.agripartage.api.bontravail;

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
import java.util.List;

/** API REST des bons de travail. Aucune règle métier ici : tout passe par {@link BonTravailService}. */
@RestController
@RequestMapping(BonTravailController.CHEMIN)
public class BonTravailController {

    static final String CHEMIN = "/api/bons-travail";

    private final BonTravailService service;

    public BonTravailController(BonTravailService service) {
        this.service = service;
    }

    @GetMapping
    public List<BonTravailDTO> lister(@RequestParam(required = false) String numInventaire) {
        List<BonTravail> bons = (numInventaire != null && !numInventaire.isBlank())
                ? service.listerParMateriel(numInventaire)
                : service.lister();
        return bons.stream().map(BonTravailDTO::depuis).toList();
    }

    @GetMapping("/{numBon}")
    public BonTravailDTO trouver(@PathVariable String numBon) {
        return BonTravailDTO.depuis(service.trouver(numBon));
    }

    @PostMapping
    public ResponseEntity<BonTravailDTO> creer(@RequestBody BonTravailDTO donnees) {
        BonTravail bon = service.creer(donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + bon.getNumBon()))
                .body(BonTravailDTO.depuis(bon));
    }

    @PutMapping("/{numBon}")
    public BonTravailDTO modifier(@PathVariable String numBon, @RequestBody BonTravailDTO donnees) {
        return BonTravailDTO.depuis(service.modifier(numBon, donnees));
    }

    @DeleteMapping("/{numBon}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable String numBon) {
        service.supprimer(numBon);
    }
}
