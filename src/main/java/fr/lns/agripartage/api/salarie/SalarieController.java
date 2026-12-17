package fr.lns.agripartage.api.salarie;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** API REST des salariés. Aucune règle métier ici : tout passe par {@link SalarieService}. */
@RestController
@RequestMapping(SalarieController.CHEMIN)
public class SalarieController {

    static final String CHEMIN = "/api/salaries";

    private final SalarieService service;

    public SalarieController(SalarieService service) {
        this.service = service;
    }

    @GetMapping
    public List<SalarieDTO> lister() {
        return service.lister().stream().map(SalarieDTO::depuis).toList();
    }

    @GetMapping("/{matricule}")
    public SalarieDTO trouver(@PathVariable String matricule) {
        return SalarieDTO.depuis(service.trouver(matricule));
    }

    @PostMapping
    public ResponseEntity<SalarieDTO> creer(@RequestBody SalarieDTO donnees) {
        Salarie salarie = service.creer(donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + salarie.getMatricule()))
                .body(SalarieDTO.depuis(salarie));
    }

    @PutMapping("/{matricule}")
    public SalarieDTO modifier(@PathVariable String matricule, @RequestBody SalarieDTO donnees) {
        return SalarieDTO.depuis(service.modifier(matricule, donnees));
    }

    @DeleteMapping("/{matricule}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable String matricule) {
        service.supprimer(matricule);
    }

    @GetMapping("/{matricule}/taux")
    public List<TauxHoraireDTO> listerTauxHoraires(@PathVariable String matricule) {
        return service.listerTauxHoraires(matricule).stream().map(TauxHoraireDTO::depuis).toList();
    }

    @GetMapping("/{matricule}/taux/{annee}")
    public TauxHoraireDTO trouverTauxHoraire(@PathVariable String matricule, @PathVariable int annee) {
        return TauxHoraireDTO.depuis(service.trouverTauxHoraire(matricule, annee));
    }

    @PostMapping("/{matricule}/taux")
    public ResponseEntity<TauxHoraireDTO> ajouterTauxHoraire(
            @PathVariable String matricule, @RequestBody TauxHoraireDTO donnees) {
        TauxHoraire taux = service.ajouterTauxHoraire(matricule, donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + matricule + "/taux/" + taux.getAnnee()))
                .body(TauxHoraireDTO.depuis(taux));
    }

    @PutMapping("/{matricule}/taux/{annee}")
    public TauxHoraireDTO modifierTauxHoraire(
            @PathVariable String matricule, @PathVariable int annee, @RequestBody TauxHoraireDTO donnees) {
        return TauxHoraireDTO.depuis(service.modifierTauxHoraire(matricule, annee, donnees));
    }
}
