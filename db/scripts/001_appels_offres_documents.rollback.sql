-- Retour arrière de 001. Les périmètres, la copie des dossiers PPM et le lien vers les fichiers d'Alfresco sont perdus :
-- sauvegarder ces tables avant.
SET NAMES utf8mb4;
DROP TABLE IF EXISTS gmp_document_ged;
DROP TABLE IF EXISTS gmp_dossier_ppm;
DROP TABLE IF EXISTS gmp_utilisateur_autorite;
DROP TABLE IF EXISTS gmp_autorite;
DROP TABLE IF EXISTS gmp_parametre;
DELETE FROM gmp_schema_version WHERE version = '001';
