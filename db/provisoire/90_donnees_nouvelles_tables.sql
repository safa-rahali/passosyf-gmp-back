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
  (7, 'D7', 'PPM-2026-007', 'Entretien des routes (exemple)', 75, 1, 'Appel d''offres ouvert', 82, '2026-01-10', '2026-02-01', '2026-06-01'),
  (8, 'D8', 'PPM-2026-008', 'Construction de deux écoles (exemple)', 75, 1, 'Appel d''offres ouvert', 82, '2026-01-10', '2026-02-01', '2026-06-01');

-- Un appel d'offres publié, avec les échanges que les fournisseurs créent depuis leur portail.
INSERT INTO appeloffres (appeloffresId, appelOffreCode, appelOffreIntitule, appelOffreObjet, natureId, modeReglementId, appelOffrePrixDoc,
    appelOffreNbrLots, appelOffreCoutEstime, appelOffreDatePublication, appelOffreDateLimiteRetrait, appelOffreDateLimiteRemise,
    appelOffreDateSeanceOuverturePlis, realisationId, etatId, appelOffreEtatPrincipale) VALUES
  (900, 'AO-EX-900', 'Réfection de routes (exemple)', 'Réfection de routes', 1, 1, 50, 1, 500000, '2026-11-01', '2026-12-01',
   '2027-01-10', '2027-01-11', 1, 1, 1);
INSERT INTO appeloffresoumissionnaire (appelOffreReference, soumissionnaireReference) VALUES (900, 1), (900, 2);
INSERT INTO correspondanceclarification (correspondanceClrId, correspondanceclrObjet, correspondanceclrDescription, correspondanceclrDate,
    correspondanceclrEtat, correspondanceclrType, appelOffreId) VALUES
  (1, 'Épaisseur de la couche', 'Quelle épaisseur est demandée ?', '2026-11-15 09:30:00', 96, 'clarification', 900),
  (2, 'Visite du site', 'Une visite est-elle prévue ?', '2026-11-16 10:00:00', 96, 'correspondance', 900);
INSERT INTO correspondanceclarificationhistorique (correspondanceclrhisMessage, correspondanceclrhisOperation, correspondanceclrhisDate, etatId, correspondanceclrId) VALUES
  ('Quelle épaisseur est demandée ?', 0, '2026-11-15', 96, 1), ('Une visite est-elle prévue ?', 0, '2026-11-16', 96, 2);
INSERT INTO plainte (plainteId, plainteObjet, plainteDescription, plainteDate, plainteAoReference, plainteSoumissionaireReference, categoriePlainteId, etat) VALUES
  (1, 'Délai trop court', 'Le délai de remise est trop court.', '2026-11-20 11:00:00', 900, 1, 1, 90);
INSERT INTO historiqueplainte (historiquePlainteMessage, historiquePlainteOperation, historiquePlainteDate, plainteId, etatId) VALUES
  ('Le délai de remise est trop court.', 0, '2026-11-20', 1, 90);

-- Un appel d'offres prêt à dépouiller : deux lots, trois fournisseurs, dont un a déposé des pièces sur le portail.
INSERT INTO cahierchargesgeneral (cahierChargesGeneralReference, cahierChargesGeneralCode, cahierChargesGeneralLibelle) VALUES
  (901, 'CC-EX-901', 'Cahier des charges (exemple)');
INSERT INTO cahierclausesadministratives (cahierClausesAdministrativesReference, cahierChargesGeneralReference, typeCahierDesChargesId) VALUES (901, 901, 1);
INSERT INTO cahierclausesfinancieresettechniques (cahierClausesFinancieresEtTechniquesReference, cahierChargesGeneralReference, typeCahierDesChargesId) VALUES (901, 901, 3);
INSERT INTO criterecahierclausesadministratives (critereId, cahierClausesAdministrativesReference, Critere_typeElimination) VALUES (1, 901, 1);
INSERT INTO criterecahierclausefintech (critereId, cahierClausesFinancieresEtTechniquesReference, Critere_noteBareme) VALUES (2, 901, 40), (3, 901, 60);
INSERT INTO appeloffres (appeloffresId, appelOffreCode, appelOffreIntitule, appelOffreObjet, natureId, modeReglementId, appelOffrePrixDoc,
    appelOffreNbrLots, appelOffreCoutEstime, appelOffreDatePublication, appelOffreDateLimiteRetrait, appelOffreDateLimiteRemise,
    appelOffreDateSeanceOuverturePlis, realisationId, etatId, appelOffreEtatPrincipale, cahierChargesGeneralReference) VALUES
  (901, 'AO-EX-901', 'Construction de deux écoles (exemple)', 'Construction de deux écoles', 1, 1, 50, 2, 3000000, '2026-10-01',
   '2026-11-01', '2026-12-01', '2026-12-02', 8, 3, 1, 901);
INSERT INTO commissionappeloffre (commissionReference, appelOffreReference) VALUES (1, 901);
INSERT INTO appeloffresoumissionnaire (appelOffreReference, soumissionnaireReference) VALUES (901, 1), (901, 2), (901, 3);
INSERT INTO lot (lotReference, appelOffreReference, lotNumOrdre, lotType, lotEtatFinancier, lotEtatTechnique, etatId, lotCode, lotLibelle,
    lotObjet, secteurActiviteeId, lotNombrePhases, lotDureeExecution, lotMontantHT, tauxTVAId, lotMontantTTC, lotPourcenntageNoteTechnique) VALUES
  (901, 901, 1, 'Lot', 'A faire', 'A faire', 10, 'LOT-EX-1', 'École A', 'École A', 1, 2, 180, 2000000, 4, 2380000, 70),
  (902, 901, 2, 'Lot', 'A faire', 'A faire', 10, 'LOT-EX-2', 'École B', 'École B', 1, 1, 120, 1000000, 4, 1190000, 70);
INSERT INTO phase (phaseReference, appelOffreReference, lotReference, phaseNumOrdre, etatId, phaseCode, phaseLibelle, phaseObjet,
    phaseMontantHT, tauxTVAId, phaseMontantTTC) VALUES
  (901, 901, 901, 1, 16, 'A-1', 'Gros œuvre', 'Gros œuvre', 1500000, 4, 1785000), (902, 901, 901, 2, 16, 'A-2', 'Finitions', 'Finitions', 500000, 4, 595000),
  (903, 901, 902, 1, 16, 'B-1', 'Travaux', 'Travaux', 1000000, 4, 1190000);
INSERT INTO soumissiondocumenttype (soumissionDocumentTypeReference, soumissionDocumentTypeLibelle) VALUES (1, 'Administratif'), (2, 'Technique'), (3, 'Financier');
INSERT INTO soumission (soumissionReference, appelOffreReference, soumissionnaireReference, etatId, soumissionRefLot, soumissionCommentaire) VALUES
  (901, 901, 1, 48, 0, 'Soumission déposée sur le portail');
INSERT INTO soumissiondocument (soumissionReference, soumissionDocumentTypeReference, soumissionDocumentNom, soumissionDocumentObjet, soumissionDocumentDateInsertion) VALUES
  (901, 1, 'Attestation fiscale', 'Dossier administratif', '2026-11-28 10:00:00'), (901, 2, 'Méthodologie', 'Offre technique', '2026-11-28 10:05:00'),
  (901, 3, 'Bordereau des prix', 'Offre financière', '2026-11-28 10:10:00');
