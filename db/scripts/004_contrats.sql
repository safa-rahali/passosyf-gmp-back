-- =============================================================================
-- 004 - Contrats (lot 6) : code unique, montants au millime, documents du marché.
-- MySQL 8.4. Aucune table héritée n'est modifiée.
-- Retour arrière : 004_contrats.rollback.sql
-- =============================================================================
SET NAMES utf8mb4;

CREATE TABLE gmp_marche (
  marche_id        INT          NOT NULL COMMENT 'marche.marcheReference',
  code             VARCHAR(100) NOT NULL,
  fournisseur_id   INT          NOT NULL COMMENT 'soumissionnaire.soumissionnaireReference',
  notifie_le       DATETIME     NULL COMMENT 'Attribution annoncée aux fournisseurs',
  cree_le          DATETIME     NOT NULL,
  cree_par         VARCHAR(100) NOT NULL,
  PRIMARY KEY (marche_id),
  UNIQUE KEY uk_gmp_marche_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Contrats créés par la nouvelle application ; les doublons hérités restent dans marche';

CREATE TABLE gmp_marche_phase (
  phase_id         INT           NOT NULL COMMENT 'phase.phaseReference',
  marche_id        INT           NOT NULL COMMENT 'marche.marcheReference',
  tva_id           INT           NOT NULL COMMENT 'tauxtva.tauxTVAId',
  montant_ht       DECIMAL(18,3) NOT NULL,
  montant_ttc      DECIMAL(18,3) NOT NULL,
  PRIMARY KEY (phase_id),
  KEY ix_gmp_marche_phase_marche (marche_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Montants exacts du contrat : les colonnes FLOAT héritées ne gardent qu''environ 7 chiffres';

CREATE TABLE gmp_document_lien (
  document_id      INT          NOT NULL COMMENT 'document.documentId',
  type             VARCHAR(30)  NOT NULL COMMENT 'Élément auquel le document est joint, par exemple MARCHE',
  element_id       INT          NOT NULL,
  PRIMARY KEY (document_id),
  KEY ix_gmp_document_lien_element (type, element_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Pour les éléments sans colonne dans la table héritée document';

INSERT INTO gmp_schema_version (version, description) VALUES ('004', 'Contrats');
