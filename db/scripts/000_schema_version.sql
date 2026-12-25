-- =============================================================================
-- 000 - Table de suivi des scripts de GMP (pas de Flyway ni de Liquibase)
-- MySQL 8.4. À lancer dans la base utilisée par GMP. Chaque script NNN insère sa ligne en fin
-- d'exécution. Base propre à GMP.
-- =============================================================================
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS gmp_schema_version (
  version      VARCHAR(10)  NOT NULL,
  description  VARCHAR(255) NOT NULL,
  applied_on   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  applied_by   VARCHAR(100) NOT NULL DEFAULT (CURRENT_USER()),
  PRIMARY KEY (version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO gmp_schema_version (version, description)
VALUES ('000', 'Table de suivi des scripts');
