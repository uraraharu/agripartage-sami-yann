-- Mot de passe choisi par l'administrateur (création ou réinitialisation) : le titulaire est invité à le changer.

ALTER TABLE compte
    ADD COLUMN mot_de_passe_provisoire BOOLEAN NOT NULL DEFAULT FALSE;

-- Comptes existants : ceux d'un titulaire ont été créés par l'administrateur avec un mot de passe provisoire.
UPDATE compte
SET mot_de_passe_provisoire = TRUE
WHERE id_personne IS NOT NULL
   OR matricule IS NOT NULL;
