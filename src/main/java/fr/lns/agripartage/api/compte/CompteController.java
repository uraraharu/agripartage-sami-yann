package fr.lns.agripartage.api.compte;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** API REST des comptes. La restriction à l'administrateur viendra avec les rôles (tâche S2). */
@RestController
@RequestMapping(CompteController.CHEMIN)
public class CompteController {

    static final String CHEMIN = "/api/comptes";

    private final CompteService service;

    public CompteController(CompteService service) {
        this.service = service;
    }

    @GetMapping
    public List<CompteDTO> lister() {
        return service.lister().stream().map(CompteDTO::depuis).toList();
    }

    @GetMapping("/{id}")
    public CompteDTO trouver(@PathVariable Integer id) {
        return CompteDTO.depuis(service.trouver(id));
    }

    @PostMapping
    public ResponseEntity<CompteDTO> creer(@RequestBody CompteDTO donnees) {
        Compte compte = service.creer(donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + compte.getId())).body(CompteDTO.depuis(compte));
    }
}
