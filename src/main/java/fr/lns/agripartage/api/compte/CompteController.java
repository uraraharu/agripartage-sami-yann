package fr.lns.agripartage.api.compte;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** API REST des comptes (réservée à l'administrateur, sauf le changement de son propre mot de passe). */
@RestController
@RequestMapping(CompteController.CHEMIN)
public class CompteController {

    public static final String CHEMIN = "/api/comptes";
    public static final String CHEMIN_MOT_DE_PASSE = CHEMIN + "/moi/mot-de-passe";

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

    @PutMapping("/moi/mot-de-passe")
    public ResponseEntity<Void> changerMotDePasse(Authentication authentification,
                                                  @RequestBody ChangementMotDePasseDTO donnees) {
        service.changerMotDePasse(authentification.getName(), donnees.motDePasseActuel(), donnees.nouveauMotDePasse());
        return ResponseEntity.noContent().build();
    }

    /** Mot de passe oublié : réservé à l'administrateur, comme tout {@code /api/comptes} hors « moi ». */
    @PutMapping("/{id}/mot-de-passe")
    public ResponseEntity<Void> reinitialiserMotDePasse(@PathVariable Integer id, Authentication authentification,
                                                        @RequestBody ReinitialisationMotDePasseDTO donnees) {
        service.reinitialiserMotDePasse(id, donnees.nouveauMotDePasse(), authentification.getName());
        return ResponseEntity.noContent().build();
    }
}
