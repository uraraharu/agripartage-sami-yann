package fr.lns.agripartage.api.piece;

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
import org.springframework.web.util.UriUtils;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** API REST des pièces de l'atelier. Aucune règle métier ici : tout passe par {@link PieceService}. */
@RestController
@RequestMapping(PieceController.CHEMIN)
public class PieceController {

    static final String CHEMIN = "/api/pieces";

    private final PieceService service;

    public PieceController(PieceService service) {
        this.service = service;
    }

    @GetMapping
    public List<PieceDTO> lister() {
        return service.lister().stream().map(PieceDTO::depuis).toList();
    }

    @GetMapping("/{refFournisseur}")
    public PieceDTO trouver(@PathVariable String refFournisseur) {
        return PieceDTO.depuis(service.trouver(refFournisseur));
    }

    @PostMapping
    public ResponseEntity<PieceDTO> creer(@RequestBody PieceDTO donnees) {
        Piece piece = service.creer(donnees);
        String segmentRef = UriUtils.encodePathSegment(piece.getRefFournisseur(), StandardCharsets.UTF_8);
        return ResponseEntity.created(URI.create(CHEMIN + "/" + segmentRef))
                .body(PieceDTO.depuis(piece));
    }

    @PutMapping("/{refFournisseur}")
    public PieceDTO modifier(@PathVariable String refFournisseur, @RequestBody PieceDTO donnees) {
        return PieceDTO.depuis(service.modifier(refFournisseur, donnees));
    }

    @PutMapping("/{refFournisseur}/reapprovisionner")
    public PieceDTO reapprovisionner(@PathVariable String refFournisseur,
                                     @RequestParam(required = false) Integer quantite) {
        return PieceDTO.depuis(service.reapprovisionner(refFournisseur, quantite));
    }

    @DeleteMapping("/{refFournisseur}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable String refFournisseur) {
        service.supprimer(refFournisseur);
    }
}
