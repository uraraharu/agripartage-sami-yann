package fr.lns.agripartage.salarie;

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
    public List<SalarieReponse> lister() {
        return service.lister().stream().map(SalarieReponse::depuis).toList();
    }

    @GetMapping("/{matricule}")
    public SalarieReponse trouver(@PathVariable String matricule) {
        return SalarieReponse.depuis(service.trouver(matricule));
    }

    @PostMapping
    public ResponseEntity<SalarieReponse> creer(@RequestBody SalarieCreation donnees) {
        Salarie salarie = service.creer(donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + salarie.getMatricule()))
                .body(SalarieReponse.depuis(salarie));
    }

    @PutMapping("/{matricule}")
    public SalarieReponse modifier(@PathVariable String matricule, @RequestBody SalarieModification donnees) {
        return SalarieReponse.depuis(service.modifier(matricule, donnees));
    }

    @DeleteMapping("/{matricule}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable String matricule) {
        service.supprimer(matricule);
    }
}
