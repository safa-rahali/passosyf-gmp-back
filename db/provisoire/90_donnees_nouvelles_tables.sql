-- DONNÉES FICTIVES pour les tables gmp_ (à passer après db/scripts). NE JAMAIS PASSER SUR UN SERVEUR.
SET NAMES utf8mb4;
INSERT INTO gmp_autorite (id, libelle) VALUES (75, 'Autorité A (exemple)'), (76, 'Autorité B (exemple)');
INSERT INTO gmp_utilisateur_autorite (identifiant, autorite_id) VALUES
  ('gestionnaire.ao.gmp', 75), ('gestionnaire.contrat.gmp', 75), ('suivi.gmp', 75), ('financier.gmp', 75), ('lecteur.gmp', 75);
INSERT INTO gmp_dossier_ppm (id, code, reference, libelle, autorite_id, type_marche_id, mode_passation, etat_id,
    date_dossier, date_lancement, date_attribution) VALUES
  (1, 'D1', 'PPM-2026-001', 'Construction d''une école (exemple)', 75, 1, 'Appel d''offres ouvert', 82, '2026-01-10', '2026-02-01', '2026-06-01'),
  (2, 'D2', 'PPM-2026-002', 'Matériel informatique, première version (exemple)', 75, 2, 'Appel d''offres ouvert', 82, '2026-01-10', '2026-02-01', '2026-06-01'),
  (3, 'D2', 'PPM-2026-002', 'Matériel informatique (exemple)', 75, 2, 'Appel d''offres ouvert', 82, '2026-01-15', '2026-02-01', '2026-06-01'),
  (4, 'D4', 'PPM-2026-004', 'Études de sol (exemple)', 76, 3, 'Consultation', 82, '2026-01-10', '2026-02-01', '2026-06-01'),
  (5, 'D5', 'PPM-2026-005', 'Dossier non validé (exemple)', 75, 1, 'Consultation', 81, '2026-01-10', '2026-02-01', '2026-06-01'),
  (6, 'D6', 'PPM-2020-006', 'Dossier ancien (exemple)', 75, 1, 'Consultation', 82, '2020-06-10', '2020-07-01', '2020-10-01'),
  (7, 'D7', 'PPM-2026-007', 'Entretien des routes (exemple)', 75, 1, 'Appel d''offres ouvert', 82, '2026-01-10', '2026-02-01', '2026-06-01');
