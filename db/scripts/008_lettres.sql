-- =============================================================================
-- 008 - Lettres (lot 10) : lettres d'acceptation et de relance, avec leurs modèles.
-- MySQL 8.4. Aucune table héritée n'est modifiée : `lettre` ne connaît pas le destinataire.
-- Retour arrière : 008_lettres.rollback.sql
-- =============================================================================
SET NAMES utf8mb4;

CREATE TABLE gmp_lettre_modele (
  type             VARCHAR(20)  NOT NULL COMMENT 'ACCEPTATION ou RELANCE',
  objet            VARCHAR(254) NOT NULL,
  corps            TEXT         NOT NULL,
  PRIMARY KEY (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE gmp_lettre (
  id               INT          NOT NULL AUTO_INCREMENT,
  type             VARCHAR(20)  NOT NULL,
  appel_offres_id  INT          NOT NULL COMMENT 'appeloffres.appeloffresId',
  marche_id        INT          NULL COMMENT 'marche.marcheReference, pour une lettre d''acceptation',
  fournisseur_id   INT          NOT NULL COMMENT 'soumissionnaire.soumissionnaireReference',
  destinataire     VARCHAR(254) NOT NULL,
  objet            VARCHAR(500) NOT NULL,
  corps            TEXT         NOT NULL COMMENT 'Texte tel qu''il a été établi',
  delai_heures     INT          NULL,
  creee_le         DATETIME     NOT NULL,
  creee_par        VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  KEY ix_gmp_lettre_appel_offres (appel_offres_id),
  KEY ix_gmp_lettre_marche (marche_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO gmp_lettre_modele (type, objet, corps) VALUES
  ('ACCEPTATION', 'Acceptation de votre offre, appel d''offres {code_ao}',
   'Madame, Monsieur,\n\nNous avons le plaisir de vous informer que votre offre pour l''appel d''offres {code_ao}, « {objet_ao} », a été acceptée.\n\nLe contrat {code_contrat}, « {objet_contrat} », est conclu pour un montant de {montant_ttc} toutes taxes comprises.\n\nVeuillez agréer, Madame, Monsieur, nos salutations distinguées.'),
  ('RELANCE', 'Pièces manquantes, appel d''offres {code_ao}',
   'Madame, Monsieur,\n\nL''examen de votre dossier pour l''appel d''offres {code_ao}, « {objet_ao} », montre que les pièces suivantes manquent :\n\n{pieces}\n\nNous vous demandons de les fournir dans un délai de {delai} heures à compter de la date de cette lettre. Passé ce délai, votre dossier pourra être écarté.\n\nVeuillez agréer, Madame, Monsieur, nos salutations distinguées.');

INSERT INTO gmp_schema_version (version, description) VALUES ('008', 'Lettres');
