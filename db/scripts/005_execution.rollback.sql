-- Retour arrière de 005. Numéro, part et montants exacts des avenants sont perdus : sauvegarder la table avant.
SET NAMES utf8mb4;
DROP TABLE IF EXISTS gmp_avenant;
DELETE FROM gmp_schema_version WHERE version = '005';
