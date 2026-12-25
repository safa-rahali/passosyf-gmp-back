-- DONNÉES FICTIVES, pour les tests et le développement seulement. NE JAMAIS PASSER SUR UN SERVEUR.
-- Libellés et valeurs inventés. Seuls les identifiants et les noms de paramètres cités par le code de
-- l'ancienne application sont repris, car les règles en dépendent.
SET NAMES utf8mb4;

INSERT INTO etatcategorie (etatcategorieId, etatcategorieLibelle) VALUES (13, 'Éléments paramétrables');
INSERT INTO etat (etatId, etatLibelle, etatOrdre, etatcategorieId) VALUES
  (67, 'Actif', 1, 13), (68, 'Inactif', 2, 13);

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
  (1, 'Cahier des clauses administratives', 'CCA'), (2, 'Cahier des clauses techniques et financières', 'CCTF');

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
