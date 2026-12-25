-- =============================================================================
-- 001 - Appels d'offres et documents (lot 3)
-- MySQL 8.4. Nouvelles tables seulement : aucune table héritée n'est modifiée.
-- Retour arrière : 001_appels_offres_documents.rollback.sql
-- =============================================================================
SET NAMES utf8mb4;

-- Paramètres des règles qui étaient écrites en dur dans l'ancien code.
CREATE TABLE gmp_parametre (
  id       INT           NOT NULL AUTO_INCREMENT,
  code     VARCHAR(100)  NOT NULL,
  valeur   DECIMAL(18,6) NULL,
  symbole  VARCHAR(10)   NULL,
  contenu  VARCHAR(500)  NULL,
  ordre    INT           NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_gmp_parametre_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO gmp_parametre (code, valeur, symbole, contenu, ordre) VALUES
  ('lot_note_technique_pourcentage', 70, '%', NULL, 1),
  ('ppm_etat_dossier_valide', 82, NULL, NULL, 2),
  ('ppm_date_minimale', NULL, NULL, '2021-01-01', 3);

-- Autorités contractantes et périmètre des utilisateurs (identifiant Keycloak).
CREATE TABLE gmp_autorite (
  id       INT          NOT NULL,
  libelle  VARCHAR(254) NOT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE gmp_utilisateur_autorite (
  id           INT          NOT NULL AUTO_INCREMENT,
  identifiant  VARCHAR(254) NOT NULL,
  autorite_id  INT          NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_gmp_utilisateur_autorite (identifiant, autorite_id),
  CONSTRAINT fk_gmp_utilisateur_autorite FOREIGN KEY (autorite_id) REFERENCES gmp_autorite (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Copie locale des dossiers de PPM : id = gmp_realisation.realisationId, cité par appeloffres.realisationId.
CREATE TABLE gmp_dossier_ppm (
  id                INT          NOT NULL,
  code              VARCHAR(254) NULL,
  reference         VARCHAR(254) NULL,
  libelle           VARCHAR(1000) NULL,
  autorite_id       INT          NOT NULL,
  type_marche_id    INT          NULL,
  mode_passation    VARCHAR(254) NULL,
  etat_id           INT          NULL,
  date_dossier      DATE         NULL,
  date_lancement    DATE         NULL,
  date_attribution  DATE         NULL,
  PRIMARY KEY (id),
  KEY ix_gmp_dossier_ppm_code (code),
  CONSTRAINT fk_gmp_dossier_ppm_autorite FOREIGN KEY (autorite_id) REFERENCES gmp_autorite (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Emplacement dans Alfresco des documents déposés par la nouvelle application (document.documentId).
CREATE TABLE gmp_document_ged (
  document_id  INT          NOT NULL,
  noeud_id     VARCHAR(64)  NOT NULL,
  nom_fichier  VARCHAR(255) NOT NULL,
  type_mime    VARCHAR(150) NOT NULL,
  taille       BIGINT       NOT NULL,
  PRIMARY KEY (document_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO gmp_schema_version (version, description) VALUES ('001', 'Appels d''offres et documents');
