-- =============================================================================
-- 002 - Notifications (lot 4) : file d'envoi et historique des e-mails.
-- MySQL 8.4. Aucune table héritée n'est modifiée.
-- Retour arrière : 002_notifications.rollback.sql
-- =============================================================================
SET NAMES utf8mb4;

CREATE TABLE gmp_notification_envoi (
  id               INT          NOT NULL AUTO_INCREMENT,
  notification_id  INT          NOT NULL COMMENT 'notification.notificationId',
  cle              VARCHAR(120) NOT NULL COMMENT 'Un même e-mail ne part qu''une fois',
  fournisseur_id   INT          NOT NULL COMMENT 'soumissionnaire.soumissionnaireReference',
  destinataire     VARCHAR(254) NOT NULL,
  objet            VARCHAR(254) NOT NULL,
  message          MEDIUMTEXT   NOT NULL,
  cree_le          DATETIME     NOT NULL,
  prochain_essai   DATETIME     NOT NULL,
  tentatives       INT          NOT NULL DEFAULT 0,
  envoye_le        DATETIME     NULL,
  erreur           VARCHAR(500) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_gmp_notification_envoi_cle (cle),
  KEY ix_gmp_notification_envoi_file (envoye_le, prochain_essai)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO gmp_schema_version (version, description) VALUES ('002', 'Notifications');
