-- =============================================================================
-- 006 - Facturation (lot 8) : montants au millime des cautions, avances et factures.
-- MySQL 8.4. Aucune table héritée n'est modifiée.
-- Retour arrière : 006_facturation.rollback.sql
-- =============================================================================
SET NAMES utf8mb4;

CREATE TABLE gmp_caution (
  caution_id       INT           NOT NULL COMMENT 'cautiondefinitive.cautionDefinitveRefrence',
  lot_id           INT           NULL COMMENT 'lot.lotReference, pour une caution d''avance ou d''avenant',
  montant          DECIMAL(18,3) NOT NULL,
  PRIMARY KEY (caution_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Montant exact, et lot concerné : la table héritée ne connaît que le contrat';

CREATE TABLE gmp_avance (
  avance_id        INT           NOT NULL COMMENT 'avance.avanceReference',
  montant_ht       DECIMAL(18,3) NOT NULL,
  montant_ttc      DECIMAL(18,3) NOT NULL,
  PRIMARY KEY (avance_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Montants exacts des avances';

CREATE TABLE gmp_facture_ligne (
  ligne_id         INT           NOT NULL COMMENT 'ligneficheverificationfacture.ligneFicheVerificationFactureReference',
  montant_ht       DECIMAL(18,3) NOT NULL,
  montant_ttc      DECIMAL(18,3) NOT NULL,
  acomptes_ttc     DECIMAL(18,3) NOT NULL COMMENT 'Acomptes de la phase déduits de cette ligne',
  PRIMARY KEY (ligne_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Montants exacts des lignes de facture';

INSERT INTO gmp_schema_version (version, description) VALUES ('006', 'Facturation');
