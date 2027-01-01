-- Ajout du rôle sur les comptes de connexion (S2).

ALTER TABLE compte
    ADD COLUMN role VARCHAR(30) NOT NULL DEFAULT 'ADHERENT';

UPDATE compte
SET role = 'ADMINISTRATEUR'
WHERE id_personne IS NULL
  AND matricule IS NULL;

ALTER TABLE compte
    ADD CONSTRAINT ck_compte_role CHECK (role IN (
        'ADHERENT',
        'RESPONSABLE_MATERIEL',
        'TRESORIERE',
        'MECANICIEN',
        'ADMINISTRATEUR'
    ));
