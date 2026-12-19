package fr.lns.agripartage.api.piece;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux pièces détachées et consommables, identifiés par leur référence fournisseur. */
public interface PieceRepository extends JpaRepository<Piece, String> {
}
