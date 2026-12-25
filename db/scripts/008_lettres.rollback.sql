-- Retour arrière de 008. Les lettres établies et les textes modifiés sont perdus : sauvegarder les tables avant.
SET NAMES utf8mb4;
DROP TABLE IF EXISTS gmp_lettre;
DROP TABLE IF EXISTS gmp_lettre_modele;
DELETE FROM gmp_schema_version WHERE version = '008';
