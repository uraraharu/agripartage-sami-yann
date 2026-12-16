package fr.lns.agripartage.intervention;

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

/** API REST des interventions d'atelier. Aucune règle métier ici : tout passe par {@link InterventionService}. */
@RestController
@RequestMapping(InterventionController.CHEMIN)
public class InterventionController {

    static final String CHEMIN = "/api/interventions";

    private final InterventionService service;

    public InterventionController(InterventionService service) {
        this.service = service;
    }

    @GetMapping
    public List<InterventionDTO> lister(@RequestParam(required = false) String numInventaire) {
        List<Intervention> interventions = (numInventaire != null && !numInventaire.isBlank())
                ? service.listerParMateriel(numInventaire)
                : service.lister();
        return interventions.stream().map(InterventionDTO::depuis).toList();
    }

    @GetMapping("/{numFicheAtelier}")
    public InterventionDTO trouver(@PathVariable String numFicheAtelier) {
        return InterventionDTO.depuis(service.trouver(numFicheAtelier));
    }

    @PostMapping
    public ResponseEntity<InterventionDTO> creer(@RequestBody InterventionDTO donnees) {
        Intervention intervention = service.creer(donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + intervention.getNumFicheAtelier()))
                .body(InterventionDTO.depuis(intervention));
    }

    @PutMapping("/{numFicheAtelier}")
    public InterventionDTO modifier(@PathVariable String numFicheAtelier, @RequestBody InterventionDTO donnees) {
        return InterventionDTO.depuis(service.modifier(numFicheAtelier, donnees));
    }

    @DeleteMapping("/{numFicheAtelier}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable String numFicheAtelier) {
        service.supprimer(numFicheAtelier);
    }
}
