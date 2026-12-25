-- Retour arrière de 004. Montants exacts et liens des documents sont perdus : sauvegarder les tables avant.
SET NAMES utf8mb4;
DROP TABLE IF EXISTS gmp_document_lien;
DROP TABLE IF EXISTS gmp_marche_phase;
DROP TABLE IF EXISTS gmp_marche;
DELETE FROM gmp_schema_version WHERE version = '004';
