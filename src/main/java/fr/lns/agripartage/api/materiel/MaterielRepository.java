package fr.lns.agripartage.api.materiel;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux matériels de la CUMA, identifiés par leur numéro d'inventaire (RG7). */
public interface MaterielRepository extends JpaRepository<Materiel, String> {
}
