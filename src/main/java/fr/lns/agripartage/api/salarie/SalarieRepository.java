package fr.lns.agripartage.api.salarie;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux salariés, identifiés par leur matricule (RG36). */
public interface SalarieRepository extends JpaRepository<Salarie, String> {
}
