-- Retour arrière de 006. Montants exacts, lots des cautions et acomptes déduits sont perdus : sauvegarder les tables avant.
SET NAMES utf8mb4;
DROP TABLE IF EXISTS gmp_facture_ligne;
DROP TABLE IF EXISTS gmp_avance;
DROP TABLE IF EXISTS gmp_caution;
DELETE FROM gmp_schema_version WHERE version = '006';
