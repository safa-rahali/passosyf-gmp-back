-- Retour arrière de 002. L'historique des e-mails envoyés est perdu : sauvegarder la table avant.
SET NAMES utf8mb4;
DROP TABLE IF EXISTS gmp_notification_envoi;
DELETE FROM gmp_schema_version WHERE version = '002';
