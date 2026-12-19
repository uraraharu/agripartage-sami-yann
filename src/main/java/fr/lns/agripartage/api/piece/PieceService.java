package fr.lns.agripartage.api.piece;

import fr.lns.agripartage.api.commun.Identifiants;
import fr.lns.agripartage.api.commun.RessourceIntrouvableException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Cas d'utilisation des pièces de l'atelier. Les règles de validation et de stock (RG44) sont portées
 * par {@link Piece} ; le service ne fait que charger, orchestrer et contrôler l'unicité de la référence.
 */
@Service
@Transactional(readOnly = true)
public class PieceService {

    private final PieceRepository repository;

    public PieceService(PieceRepository repository) {
        this.repository = repository;
    }

    public List<Piece> lister() {
        return repository.findAll(Sort.by("libelle"));
    }

    public Piece trouver(String refFournisseur) {
        return repository.findById(refFournisseur)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Aucune pièce avec la référence " + refFournisseur));
    }

    @Transactional
    public Piece creer(PieceDTO donnees) {
        int stock = exigerQuantiteStock(donnees.quantiteStock());
        Piece piece = new Piece(donnees.refFournisseur(), donnees.libelle(), donnees.prixUnitaire(), stock);
        if (repository.existsById(piece.getRefFournisseur())) {
            throw new IllegalStateException(
                    "Une pièce avec la référence " + piece.getRefFournisseur() + " existe déjà");
        }
        return repository.save(piece);
    }

    /**
     * La référence fournisseur de l'URL fait foi.
     * En cas de donnée invalide, l'exception annule la transaction et laisse la pièce inchangée.
     */
    @Transactional
    public Piece modifier(String refFournisseur, PieceDTO donnees) {
        Identifiants.verifierCoherence("La référence fournisseur", refFournisseur, donnees.refFournisseur());
        Piece piece = trouver(refFournisseur);
        int stock = exigerQuantiteStock(donnees.quantiteStock());
        piece.mettreAJour(donnees.libelle(), donnees.prixUnitaire(), stock);
        return piece;
    }

    @Transactional
    public Piece reapprovisionner(String refFournisseur, Integer quantite) {
        if (quantite == null) {
            throw new IllegalArgumentException("La quantité réapprovisionnée est obligatoire");
        }
        Piece piece = trouver(refFournisseur);
        piece.reapprovisionner(quantite);
        return piece;
    }

    @Transactional
    public void supprimer(String refFournisseur) {
        repository.delete(trouver(refFournisseur));
    }

    private static int exigerQuantiteStock(Integer quantiteStock) {
        if (quantiteStock == null) {
            throw new IllegalArgumentException("La quantité en stock est obligatoire");
        }
        return quantiteStock;
    }
}
