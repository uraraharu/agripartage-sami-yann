package fr.lns.agripartage.api.categorie;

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
    public List<CategorieDTO> lister() {
        return service.lister().stream().map(CategorieDTO::depuis).toList();
    }

    @GetMapping("/{id}")
    public CategorieDTO trouver(@PathVariable Integer id) {
        return CategorieDTO.depuis(service.trouver(id));
    }

    @PostMapping
    public ResponseEntity<CategorieDTO> creer(@RequestBody CategorieDTO donnees) {
        Categorie categorie = service.creer(donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + categorie.getId()))
                .body(CategorieDTO.depuis(categorie));
    }

    @PutMapping("/{id}")
    public CategorieDTO modifier(@PathVariable Integer id, @RequestBody CategorieDTO donnees) {
        return CategorieDTO.depuis(service.modifier(id, donnees));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Integer id) {
        service.supprimer(id);
    }

    @GetMapping("/{id}/tarifs")
    public List<TarifDTO> listerTarifs(@PathVariable Integer id) {
        return service.listerTarifs(id).stream().map(TarifDTO::depuis).toList();
    }

    @GetMapping("/{id}/tarifs/{annee}")
    public TarifDTO trouverTarif(@PathVariable Integer id, @PathVariable int annee) {
        return TarifDTO.depuis(service.trouverTarif(id, annee));
    }

    @PostMapping("/{id}/tarifs")
    public ResponseEntity<TarifDTO> ajouterTarif(@PathVariable Integer id, @RequestBody TarifDTO donnees) {
        Tarif tarif = service.ajouterTarif(id, donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + id + "/tarifs/" + tarif.getAnnee()))
                .body(TarifDTO.depuis(tarif));
    }

    @PutMapping("/{id}/tarifs/{annee}")
    public TarifDTO modifierTarif(@PathVariable Integer id, @PathVariable int annee,
                                  @RequestBody TarifDTO donnees) {
        return TarifDTO.depuis(service.modifierTarif(id, annee, donnees));
    }
}
