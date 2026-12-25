-- DONNÉES FICTIVES, pour les tests et le développement seulement. NE JAMAIS PASSER SUR UN SERVEUR.
-- Libellés et valeurs inventés. Seuls les identifiants et les noms de paramètres cités par le code de
-- l'ancienne application sont repris, car les règles en dépendent.
SET NAMES utf8mb4;

-- États : le code hérité les lit par catégorie et ordre, parfois par identifiant. Libellés déduits de l'usage.
INSERT INTO etatcategorie (etatcategorieId, etatcategorieLibelle) VALUES
  (1, 'Appel d''offres'), (2, 'Lot'), (3, 'Phase'), (4, 'Marché'), (6, 'Avance'), (8, 'Caution'), (9, 'Soumission'),
  (10, 'Commission'), (12, 'Facture'), (13, 'Éléments paramétrables'), (14, 'Compte fournisseur'), (15, 'Fournisseur');
INSERT INTO etat (etatId, etatLibelle, etatOrdre, etatcategorieId) VALUES
  (1, 'Créé', 1, 1), (2, 'Commission affectée', 2, 1), (3, 'Publié', 3, 1), (4, 'Annulé', 8, 1),
  (5, 'En dépouillement', 4, 1), (7, 'Dépouillement validé', 5, 1), (8, 'Dépouillé', 6, 1), (9, 'Contrat conclu', 7, 1),
  (10, 'Créé', 1, 2), (11, 'En cours', 2, 2), (12, 'Finalisé', 3, 2), (13, 'Validé', 4, 2),
  (14, 'Réceptionné provisoirement', 5, 2), (15, 'Réceptionné définitivement', 6, 2),
  (16, 'Créée', 1, 3), (17, 'En cours', 2, 3), (18, 'Finalisée', 3, 3), (19, 'Validée', 4, 3),
  (21, 'Signé', 1, 4), (22, 'En cours', 2, 4), (23, 'Finalisé', 3, 4), (24, 'Validé', 4, 4),
  (25, 'Réceptionné provisoirement', 5, 4), (26, 'Réceptionné définitivement', 6, 4), (27, 'Clôturé', 7, 4),
  (28, 'Résilié', 8, 4), (30, 'Demandée', 1, 6), (31, 'Accordée', 2, 6), (33, 'Demandée', 1, 8), (34, 'Reçue', 2, 8),
  (40, 'Créée', 1, 10), (44, 'Créée', 1, 12), (48, 'Déposée', 1, 9),
  (67, 'Actif', 1, 13), (68, 'Inactif', 2, 13), (69, 'Inactif', 1, 14), (71, 'Actif', 2, 14),
  (86, 'État 86', 1, 15), (87, 'État 87', 2, 15);

INSERT INTO etat_principale (etat_principale_id, etat_principale_disgnation, etat_principale_ordre) VALUES
  (1, 'Avant dépouillement', 1), (2, 'Administratif', 2), (3, 'Financier', 3), (4, 'Technique', 4), (5, 'Validation', 5);
INSERT INTO etat_secondaire (etat_secondaire_id, etat_secondaire_disgnation, etat_secondaire_ordre) VALUES
  (1, 'État secondaire 1', 1), (2, 'État secondaire 2', 2), (3, 'État secondaire 3', 3), (4, 'État secondaire 4', 4),
  (5, 'État secondaire 5', 5), (6, 'État secondaire 6', 6), (7, 'État secondaire 7', 7), (8, 'État secondaire 8', 8),
  (9, 'État secondaire 9', 9), (10, 'État secondaire 10', 10), (11, 'État secondaire 11', 11);
INSERT INTO documentcategorie (documentCategorieId, documentCategorieLibelle) VALUES
  (1, 'Appel d''offres'), (4, 'Plainte'), (5, 'Clarification'), (6, 'Correspondance');

INSERT INTO typemarche (typeMarcheId, typeMarcheLibelle, typeMarcheAcronyme, typeMarcheDescription, typeMarcheOrdre, etatId) VALUES
  (1, 'Travaux', 'TRX', 'Marchés de travaux', 1, 67), (2, 'Fournitures', 'FRN', 'Marchés de fournitures', 2, 67),
  (3, 'Services', 'SRV', 'Marchés de services', 3, 67);
INSERT INTO nature (natureId, natureLibelle, natureCategorie, natureDescription) VALUES
  (1, 'Marché simple', 'AO', 'Marché simple'), (2, 'Marché cadre', 'AO', 'Marché cadre');
INSERT INTO modereglement (modeReglementId, modeReglementLibelle) VALUES (1, 'Virement'), (2, 'Chèque');
INSERT INTO motif (motifId, motifLibelle, motifCategorie, motifDescription) VALUES
  (1, 'Pièce manquante', 'Soumission', 'Une pièce exigée est absente'),
  (2, 'Défaillance du titulaire', 'Résiliation', 'Le titulaire n''exécute pas le marché');
INSERT INTO tauxtva (tauxTVAId, tauxTVAValeur) VALUES (1, 0), (2, 7), (3, 13), (4, 19);
INSERT INTO devise (deviseId, deviseIdentifiant, deviseNom, deviseNbDecimale, deviseNomDecimale) VALUES
  (1, 'TND', 'Dinar tunisien', 3, 'Millime'), (2, 'EUR', 'Euro', 2, 'Centime');
INSERT INTO pays (paysId, paysCode, paysLibelle, deviseId) VALUES (1, 'TN', 'Tunisie', 1), (2, 'FR', 'France', 2);
INSERT INTO gouvernerat (gouverneratId, gouverneratLibelle, paysId) VALUES (1, 'Tunis', 1), (2, 'Sfax', 1);
INSERT INTO ville (villeId, villeNom, gouverneratId) VALUES (1, 'Tunis', 1), (2, 'Sfax', 2);

INSERT INTO typecritere (typeCritereId, typeCritereNom, typeCritereDescription) VALUES
  (1, 'Administratif', 'Pièces administratives'), (2, 'Technique', 'Critères techniques'),
  (3, 'Financier', 'Critères financiers');
INSERT INTO naturecritere (natureCritereId, natureCritereLibelle) VALUES (1, 'Quantitatif'), (2, 'Qualitatif');
INSERT INTO operateur (operateurId, operateurNom) VALUES (1, '>='), (2, '<='), (3, '=');
INSERT INTO critere (critereId, operateurId, typeCritereId, natureCritereId, critereLibelle, critereRaccourci,
                     critereTypeElimination, critereNoteBareme, critereValeurLimite) VALUES
  (1, NULL, 1, 2, 'Attestation fiscale', 'ATT-FISC', 1, NULL, NULL),
  (2, 1, 2, 1, 'Références similaires', 'REF', 0, 40, 3),
  (3, NULL, 2, 2, 'Méthodologie', 'METH', 0, 60, NULL);
INSERT INTO categorieprojet (categorieProjetId, categorieProjetLibelle, categorieProjetEnsembleCritere) VALUES
  (1, 'Bâtiment', 'Critères des travaux de bâtiment');
INSERT INTO criterecategoriecritere (categorieProjetId, critereId, Critere_typeElimination) VALUES (1, 1, 1);
INSERT INTO typecahierdescharges (typeCahierDesChargesId, typeCahierDesChargesDescription, typeCahierDesChargesCode) VALUES
  (1, 'Cahier des clauses administratives générales', 'CCAG'), (2, 'Cahier des clauses administratives particulières', 'CCAP'),
  (3, 'Cahier des clauses techniques particulières', 'CCTP'), (4, 'Cahier des prescriptions spécifiques', 'CPS');

INSERT INTO formejuridique (formeJuridiqueId, formeJuridiqueNom) VALUES (1, 'SARL'), (2, 'SA');
INSERT INTO fonction (fonctionId, fonctionLibelle) VALUES (1, 'Gérant'), (2, 'Directeur commercial');
INSERT INTO blacklistemotif (blackListeMotiftId, blackListeMotifLibelle, blackListeMotifDescription) VALUES
  (1, 'Fausse déclaration', 'Document falsifié ou déclaration inexacte');
INSERT INTO secteuractivitee (secteurActiviteeId, secteurActiviteeLibelle) VALUES (1, 'Génie civil'), (2, 'Informatique');

INSERT INTO typepv (typePVId, typePVNom, typePVCategorie, typePVDescription) VALUES
  (2, 'PV type 2', 'Phase', 'Libellé réel attendu du dump'), (3, 'PV type 3', 'Lot', 'Libellé réel attendu du dump'),
  (4, 'PV type 4', 'Lot', 'Libellé réel attendu du dump'), (6, 'PV type 6', 'Marché', 'Libellé réel attendu du dump'),
  (7, 'PV type 7', 'Marché', 'Libellé réel attendu du dump'), (8, 'PV type 8', 'Marché', 'Libellé réel attendu du dump');
INSERT INTO typefichesuivitechnique (typeFicheSuiviTechniqueId, typeFicheSuiviTechniqueLibelle) VALUES (1, 'Visite de chantier');
INSERT INTO typelettre (typeLettreId, typeLettreLibelle) VALUES (1, 'Lettre d''acceptation'), (2, 'Lettre de relance');
INSERT INTO typeficheverificationfacture (typeFicheVerificationFactureId, typeFicheVerificationFactureLibelle) VALUES
  (1, 'Facture type 1'), (2, 'Facture type 2');
INSERT INTO typeintervention (typeInterventionId, typeInterventionLibelle) VALUES (1, 'Réparation');
INSERT INTO priorite (prioriteId, prioritelibelle, prioriteOrdre) VALUES (1, 'Haute', 1), (2, 'Normale', 2);
INSERT INTO categorieplainte (categoriePlainteId, categoriePlainteLibelle) VALUES (1, 'Procédure');

INSERT INTO variables (variablesId, variablesLibelle, variablesValeur, variablesSymbole, variablesContenu, variablesOrdre) VALUES
  (1, 'Republique_Nom', NULL, NULL, 'République (exemple)', NULL),
  (2, 'Ministere_Nom', NULL, NULL, 'Ministère (exemple)', NULL),
  (3, 'Nom_Societe', NULL, NULL, 'Organisme (exemple)', NULL),
  (4, 'Ville_Nom', NULL, NULL, 'Tunis', NULL),
  (5, 'unite_montant_sources_financement', NULL, NULL, 'TND', NULL),
  (6, 'nombre_Heures', 48, 'h', NULL, NULL),
  (7, 'lien_Portail', NULL, NULL, 'https://portail.exemple.test', NULL);
INSERT INTO variablestemplate (variablesId, variablesLibelle, variablesValeur, variablesSymbole, variablesContenu, variablesOrdre) VALUES
  (1, 'lot_avance_pourcentage', 20, '%', 'Avance maximale (valeur fictive)', 1),
  (2, 'marche_avenant_pourcentage', 20, '%', 'Avenant maximal (valeur fictive)', 2),
  (3, 'marche_caution_pourcentage', 10, '%', 'Caution définitive maximale (valeur fictive)', 3),
  (4, 'avance_caution_pourcentage', 100, '%', 'Caution d''avance maximale (valeur fictive)', 4),
  (5, 'avenant_caution_pourcentage', 10, '%', 'Caution d''avenant maximale (valeur fictive)', 5);

INSERT INTO utilisateurs (utilisateursMatricule, utilisateursNom, utilisateursPrenom, utilisateursLogin) VALUES
  (101, 'Exemple', 'Amina', 'commission.gmp'), (102, 'Exemple', 'Karim', NULL), (103, 'Exemple', 'Leila', NULL),
  (104, 'Exemple', 'Sami', NULL);
INSERT INTO soumissionnaire (soumissionnaireReference, soumissionnaireRaisonSociale, soumissionnaireMatriculeFiscale,
    soumissionnaireNom, soumissionnairePrenom, soumissionnaireMailEntreprise, formeJuridiqueId, soumissionnairePays,
    soumissionnaireGouvernorat, soumissionnaireVille, etatId, soumissionnaireEtatCompte) VALUES
  (1, 'Fournisseur Alpha (exemple)', 'EX0000001', 'Alpha', 'Test', 'contact@alpha.exemple.test', 1, 1, 1, 1, 87, 71),
  (2, 'Fournisseur Beta (exemple)', 'EX0000002', 'Beta', 'Test', 'contact@beta.exemple.test', 2, 1, 2, 2, 87, 71),
  (3, 'Fournisseur Gamma (exemple)', 'EX0000003', 'Gamma', 'Test', 'contact@gamma.exemple.test', 1, 1, 1, 1, 87, 71);
INSERT INTO soumissionnairetypemarche (soumissionnaireId, typeMarcheId) VALUES (1, 1), (1, 2), (2, 1), (3, 1);
INSERT INTO commission (commissionReference, etatId, commissionIntitule, commissionObjet, commisssionPresidentMatricule,
    commissionDateCreation, commissionNbrMembres) VALUES
  (1, 40, 'Commission Travaux', 'Dépouillement des travaux', 101, '2026-01-05 09:00:00', 3),
  (2, 40, 'Commission Services', 'Dépouillement des services', 102, '2026-01-06 09:00:00', 2);
INSERT INTO utilisateurscommission (commissionReference, utilisateursMatricule) VALUES (1, 102), (1, 103), (2, 104);
