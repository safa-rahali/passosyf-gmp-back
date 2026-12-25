-- Retour arrière de 003. Ordres, montants exacts et motifs sont perdus : sauvegarder les tables avant.
SET NAMES utf8mb4;
DROP TABLE IF EXISTS gmp_decision_lot;
DROP TABLE IF EXISTS gmp_offre_phase;
DROP TABLE IF EXISTS gmp_depouillement;
DELETE FROM gmp_schema_version WHERE version = '003';
