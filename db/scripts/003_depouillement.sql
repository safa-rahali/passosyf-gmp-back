-- =============================================================================
-- 003 - Dépouillement (lot 5) : ordre choisi, offres au millime, décision par lot.
-- MySQL 8.4. Aucune table héritée n'est modifiée.
-- Retour arrière : 003_depouillement.rollback.sql
-- =============================================================================
SET NAMES utf8mb4;

CREATE TABLE gmp_depouillement (
  appel_offres_id  INT          NOT NULL COMMENT 'appeloffres.appeloffresId',
  ordre            VARCHAR(3)   NOT NULL COMMENT 'ATF ou AFT : administratif, technique, financier',
  ouvert_le        DATETIME     NOT NULL,
  ouvert_par       VARCHAR(100) NOT NULL,
  PRIMARY KEY (appel_offres_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE gmp_offre_phase (
  soumission_id    INT           NOT NULL COMMENT 'soumission.soumissionReference',
  phase_id         INT           NOT NULL COMMENT 'phase.phaseReference',
  tva_id           INT           NOT NULL COMMENT 'tauxtva.tauxTVAId',
  montant_ht       DECIMAL(18,3) NOT NULL,
  montant_ttc      DECIMAL(18,3) NOT NULL,
  PRIMARY KEY (soumission_id, phase_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Montants exacts des offres : les colonnes FLOAT héritées ne gardent qu''environ 7 chiffres';

CREATE TABLE gmp_decision_lot (
  lot_id           INT          NOT NULL COMMENT 'lot.lotReference',
  resultat_id      INT          NULL COMMENT 'resultat.resultatReference ; vide pour un lot infructueux',
  motif            VARCHAR(500) NULL COMMENT 'Choix entre des offres au même montant',
  decide_le        DATETIME     NOT NULL,
  decide_par       VARCHAR(100) NOT NULL,
  PRIMARY KEY (lot_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO gmp_schema_version (version, description) VALUES ('003', 'Dépouillement');
