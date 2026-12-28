package fr.lns.agripartage.api.materiel;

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

/** API REST du parc de matériel. Aucune règle métier ici : tout passe par {@link MaterielService}. */
@RestController
@RequestMapping(MaterielController.CHEMIN)
public class MaterielController {

    static final String CHEMIN = "/api/materiels";

    private final MaterielService service;

    public MaterielController(MaterielService service) {
        this.service = service;
    }

    @GetMapping
    public List<MaterielDTO> lister(@RequestParam(required = false) EtatMateriel etat) {
        return service.lister(etat).stream().map(MaterielDTO::depuis).toList();
    }

    @GetMapping("/{numInventaire}")
    public MaterielDTO trouver(@PathVariable String numInventaire) {
        return MaterielDTO.depuis(service.trouver(numInventaire));
    }

    @PostMapping
    public ResponseEntity<MaterielDTO> creer(@RequestBody MaterielDTO donnees) {
        Materiel materiel = service.creer(donnees);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + materiel.getNumInventaire()))
                .body(MaterielDTO.depuis(materiel));
    }

    @PutMapping("/{numInventaire}")
    public MaterielDTO modifier(@PathVariable String numInventaire, @RequestBody MaterielDTO donnees) {
        return MaterielDTO.depuis(service.modifier(numInventaire, donnees));
    }

    @PutMapping("/{numInventaire}/etat")
    public MaterielDTO changerEtat(@PathVariable String numInventaire, @RequestParam EtatMateriel etat) {
        return MaterielDTO.depuis(service.changerEtat(numInventaire, etat));
    }

    @DeleteMapping("/{numInventaire}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable String numInventaire) {
        service.supprimer(numInventaire);
    }

    @GetMapping("/{numInventaire}/cout-entretien")
    public CoutEntretienDTO coutEntretien(@PathVariable String numInventaire, @RequestParam int annee) {
        return new CoutEntretienDTO(numInventaire, annee, service.coutEntretien(numInventaire, annee));
    }
}
