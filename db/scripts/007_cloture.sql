-- =============================================================================
-- 007 - Réceptions et clôture (lot 9) : taux du décompte, lus par leur nom.
-- MySQL 8.4. Aucune table héritée n'est modifiée.
-- L'ancien code lisait ces taux par leur position dans variablestemplate (7, 8, 11 et 12) et employait
-- le plafond des pénalités comme taux de retenue de garantie. Ils sont à renseigner dans l'écran « Paramètres ».
-- Retour arrière : 007_cloture.rollback.sql
-- =============================================================================
SET NAMES utf8mb4;

INSERT INTO gmp_parametre (code, valeur, symbole, contenu, ordre) VALUES
  ('retenue_garantie_pourcentage', NULL, '%', NULL, 10),
  ('retenue_source_tva_pourcentage', NULL, '%', NULL, 11),
  ('retenue_source_impot_pourcentage', NULL, '%', NULL, 12),
  ('penalite_retard_jour_pour_mille', NULL, '‰', NULL, 13),
  ('penalite_retard_plafond_pourcentage', NULL, '%', NULL, 14);

INSERT INTO gmp_schema_version (version, description) VALUES ('007', 'Réceptions et clôture');
