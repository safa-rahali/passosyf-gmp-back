-- =============================================================================
-- 005 - Exécution (lot 7) : numéro, part et montants exacts des avenants.
-- MySQL 8.4. Aucune table héritée n'est modifiée.
-- Retour arrière : 005_execution.rollback.sql
-- =============================================================================
SET NAMES utf8mb4;

CREATE TABLE gmp_avenant (
  lot_id           INT           NOT NULL COMMENT 'lot.lotReference, avec lot.lotType = Avenant',
  phase_id         INT           NOT NULL COMMENT 'phase.phaseReference, phase unique de l''avenant',
  marche_id        INT           NOT NULL COMMENT 'marche.marcheReference',
  numero           INT           NOT NULL,
  pourcentage      DECIMAL(9,3)  NOT NULL COMMENT 'Part du montant HT initial du contrat',
  tva_id           INT           NOT NULL COMMENT 'tauxtva.tauxTVAId',
  montant_ht       DECIMAL(18,3) NOT NULL,
  montant_ttc      DECIMAL(18,3) NOT NULL,
  cree_le          DATETIME      NOT NULL,
  cree_par         VARCHAR(100)  NOT NULL,
  PRIMARY KEY (lot_id),
  UNIQUE KEY uk_gmp_avenant_phase (phase_id),
  UNIQUE KEY uk_gmp_avenant_numero (marche_id, numero)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Avenants créés par la nouvelle application ; les avenants hérités restent dans lot et phase';

INSERT INTO gmp_schema_version (version, description) VALUES ('005', 'Exécution');
