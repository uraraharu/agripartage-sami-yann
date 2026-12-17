package fr.lns.agripartage.api.personne;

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

/** API REST des personnes adhérentes. Aucune règle métier ici : tout passe par {@link PersonneService}. */
@RestController
@RequestMapping(PersonneController.CHEMIN)
public class PersonneController {

    static final String CHEMIN = "/api/personnes";

    private final PersonneService service;

    public PersonneController(PersonneService service) {
        this.service = service;
    }

    @GetMapping
    public List<PersonneDTO> lister(@RequestParam(required = false) String siret) {
        List<Personne> personnes = (siret != null && !siret.isBlank())
                ? service.listerParExploitation(siret.strip())
                : service.lister();
        return personnes.stream().map(PersonneDTO::depuis).toList();
    }

    @GetMapping("/{id}")
    public PersonneDTO trouver(@PathVariable Integer id) {
        return PersonneDTO.depuis(service.trouver(id));
    }

    @PostMapping
    public ResponseEntity<PersonneDTO> creer(@RequestBody PersonneDTO donnees) {
        Personne personne = service.creer(donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + personne.getId()))
                .body(PersonneDTO.depuis(personne));
    }

    @PutMapping("/{id}")
    public PersonneDTO modifier(@PathVariable Integer id, @RequestBody PersonneDTO donnees) {
        return PersonneDTO.depuis(service.modifier(id, donnees));
    }

    @PutMapping("/{id}/representant")
    public PersonneDTO designerRepresentant(@PathVariable Integer id) {
        return PersonneDTO.depuis(service.designerRepresentant(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Integer id) {
        service.supprimer(id);
    }
}
