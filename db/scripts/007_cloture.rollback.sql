-- Retour arrière de 007. Les taux saisis sont perdus : les noter avant.
SET NAMES utf8mb4;
DELETE FROM gmp_parametre WHERE code IN ('retenue_garantie_pourcentage', 'retenue_source_tva_pourcentage', 'retenue_source_impot_pourcentage',
  'penalite_retard_jour_pour_mille', 'penalite_retard_plafond_pourcentage');
DELETE FROM gmp_schema_version WHERE version = '007';
