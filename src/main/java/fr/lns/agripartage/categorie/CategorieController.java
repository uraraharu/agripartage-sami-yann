package fr.lns.agripartage.categorie;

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

/** API REST des catégories de matériel. */
@RestController
@RequestMapping(CategorieController.CHEMIN)
public class CategorieController {

    static final String CHEMIN = "/api/categories";

    private final CategorieService service;

    public CategorieController(CategorieService service) {
        this.service = service;
    }

    @GetMapping
    public List<CategorieReponse> lister() {
        return service.lister().stream().map(CategorieReponse::depuis).toList();
    }

    @GetMapping("/{id}")
    public CategorieReponse trouver(@PathVariable Integer id) {
        return CategorieReponse.depuis(service.trouver(id));
    }

    @PostMapping
    public ResponseEntity<CategorieReponse> creer(@RequestBody CategorieCreation donnees) {
        Categorie categorie = service.creer(donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + categorie.getId()))
                .body(CategorieReponse.depuis(categorie));
    }

    @PutMapping("/{id}")
    public CategorieReponse modifier(@PathVariable Integer id, @RequestBody CategorieModification donnees) {
        return CategorieReponse.depuis(service.modifier(id, donnees));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Integer id) {
        service.supprimer(id);
    }
}
