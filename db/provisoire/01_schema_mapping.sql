-- SCHÉMA PROVISOIRE, pour les tests et le développement seulement. NE JAMAIS PASSER SUR UN SERVEUR.
-- Produit à partir du mapping Hibernate de l'ancienne application (110 tables), faute du dump de GMP.
-- Ce n'est pas la base réelle : types, index, clés étrangères et auto-incréments sont ceux que le
-- mapping laisse supposer. À supprimer dès que la base de référence anonymisée sera disponible.
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE `admin` (
  `adminId` int NOT NULL AUTO_INCREMENT,
  `adminNom` varchar(20),
  `adminCIN` varchar(10),
  `adminLogin` varchar(20),
  `motDePasse` varchar(20),
  `adminAdresse` varchar(50),
  `adminMail` varchar(50),
  `adminTelephone` int,
  `adminsuppression` tinyint(1),
  PRIMARY KEY (`adminId`)
) ENGINE=InnoDB;

CREATE TABLE `appeloffreclarification` (
  `appelOffreClarificationId` int NOT NULL AUTO_INCREMENT,
  `appelOffreClarificationDate` date,
  `appelOffreClarificationTitre` varchar(254),
  `appelOffreClarificationDescription` varchar(1000),
  `appelOffreId` int NOT NULL,
  PRIMARY KEY (`appelOffreClarificationId`),
  CONSTRAINT `fk_appeloffreclarification_0` FOREIGN KEY (`appelOffreId`) REFERENCES `appeloffres` (`appeloffresId`)
) ENGINE=InnoDB;

CREATE TABLE `appeloffres` (
  `appeloffresId` int NOT NULL AUTO_INCREMENT,
  `modeReglementId` int NOT NULL,
  `cahierClausesAdministrativesReference` int,
  `etatId` int NOT NULL,
  `cahierChargesGeneralReference` int,
  `appelOffreEtatPrincipale` int,
  `natureId` int NOT NULL,
  `appelOffreCode` varchar(254),
  `appelOffreIntitule` varchar(254),
  `appelOffreObjet` varchar(254),
  `appelOffreDatePublication` date,
  `appelOffreDateLimiteRemise` date,
  `appelOffreDateLimiteRetrait` date,
  `appelOffreDateSeanceOuverturePlis` date,
  `appelOffreCoutEstime` float,
  `appelOffreNbrLots` int,
  `appelOffrePrixDoc` float,
  `realisationId` int,
  `detailsAnnulation` varchar(255),
  `appelOffreAvis` varchar(255),
  PRIMARY KEY (`appeloffresId`),
  CONSTRAINT `fk_appeloffres_0` FOREIGN KEY (`modeReglementId`) REFERENCES `modereglement` (`modeReglementId`),
  CONSTRAINT `fk_appeloffres_1` FOREIGN KEY (`cahierClausesAdministrativesReference`) REFERENCES `cahierclausesadministratives` (`cahierClausesAdministrativesReference`),
  CONSTRAINT `fk_appeloffres_2` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`),
  CONSTRAINT `fk_appeloffres_3` FOREIGN KEY (`cahierChargesGeneralReference`) REFERENCES `cahierchargesgeneral` (`cahierChargesGeneralReference`),
  CONSTRAINT `fk_appeloffres_4` FOREIGN KEY (`appelOffreEtatPrincipale`) REFERENCES `etat_principale` (`etat_principale_id`),
  CONSTRAINT `fk_appeloffres_5` FOREIGN KEY (`natureId`) REFERENCES `nature` (`natureId`)
) ENGINE=InnoDB;

CREATE TABLE `appeloffresoumissionnaire` (
  `appelOffreReference` int NOT NULL,
  `soumissionnaireReference` int NOT NULL,
  `appeloffresId` int,
  PRIMARY KEY (`appelOffreReference`, `soumissionnaireReference`)
) ENGINE=InnoDB;

CREATE TABLE `avance` (
  `avanceReference` int NOT NULL AUTO_INCREMENT,
  `modeReglementId` int NOT NULL,
  `etatId` int NOT NULL,
  `avanceDateAccord` datetime,
  `avanceMontantHT` float,
  `avanceMontantTTC` float,
  `lotReference` int NOT NULL,
  `avanceIntitule` varchar(45),
  `avanceDescription` varchar(254),
  `avanceDateDemande` datetime,
  `avancePourcentageDemande` float,
  `appelOffreReference` int,
  PRIMARY KEY (`avanceReference`),
  CONSTRAINT `fk_avance_0` FOREIGN KEY (`modeReglementId`) REFERENCES `modereglement` (`modeReglementId`),
  CONSTRAINT `fk_avance_1` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`),
  CONSTRAINT `fk_avance_2` FOREIGN KEY (`lotReference`, `appelOffreReference`) REFERENCES `lot` (`lotReference`, `appelOffreReference`)
) ENGINE=InnoDB;

CREATE TABLE `blacklistemotif` (
  `blackListeMotiftId` int NOT NULL AUTO_INCREMENT,
  `blackListeMotifLibelle` varchar(100),
  `blackListeMotifDescription` varchar(1000),
  PRIMARY KEY (`blackListeMotiftId`)
) ENGINE=InnoDB;

CREATE TABLE `cahierchargesgeneral` (
  `cahierChargesGeneralReference` int NOT NULL AUTO_INCREMENT,
  `cahierChargesGeneralLibelle` varchar(254),
  `cahierChargesGeneralCode` varchar(45),
  PRIMARY KEY (`cahierChargesGeneralReference`)
) ENGINE=InnoDB;

CREATE TABLE `cahierclausesadministratives` (
  `cahierClausesAdministrativesReference` int NOT NULL AUTO_INCREMENT,
  `cahierChargesGeneralReference` int NOT NULL,
  `typeCahierDesChargesId` int NOT NULL,
  `cahierClausesAdministrativesObjet` varchar(254),
  `cahierClausesAdministrativesCode` varchar(254),
  PRIMARY KEY (`cahierClausesAdministrativesReference`),
  CONSTRAINT `fk_cahierclausesadministratives_0` FOREIGN KEY (`cahierChargesGeneralReference`) REFERENCES `cahierchargesgeneral` (`cahierChargesGeneralReference`),
  CONSTRAINT `fk_cahierclausesadministratives_1` FOREIGN KEY (`typeCahierDesChargesId`) REFERENCES `typecahierdescharges` (`typeCahierDesChargesId`)
) ENGINE=InnoDB;

CREATE TABLE `cahierclausesfinancieresettechniques` (
  `cahierClausesFinancieresEtTechniquesReference` int NOT NULL AUTO_INCREMENT,
  `cahierChargesGeneralReference` int NOT NULL,
  `typeCahierDesChargesId` int NOT NULL,
  `cahierClausesFinancieresEtTechniquesObjet` varchar(254),
  `cahierClausesFinanciereEtTechniquesCode` varchar(254),
  PRIMARY KEY (`cahierClausesFinancieresEtTechniquesReference`),
  CONSTRAINT `fk_cahierclausesfinancieresettechniques_0` FOREIGN KEY (`cahierChargesGeneralReference`) REFERENCES `cahierchargesgeneral` (`cahierChargesGeneralReference`),
  CONSTRAINT `fk_cahierclausesfinancieresettechniques_1` FOREIGN KEY (`typeCahierDesChargesId`) REFERENCES `typecahierdescharges` (`typeCahierDesChargesId`)
) ENGINE=InnoDB;

CREATE TABLE `categorieplainte` (
  `categoriePlainteId` int NOT NULL AUTO_INCREMENT,
  `categoriePlainteLibelle` varchar(254),
  PRIMARY KEY (`categoriePlainteId`)
) ENGINE=InnoDB;

CREATE TABLE `categorieprojet` (
  `categorieProjetId` int NOT NULL AUTO_INCREMENT,
  `categorieProjetLibelle` varchar(254),
  `categorieProjetEnsembleCritere` varchar(254),
  PRIMARY KEY (`categorieProjetId`)
) ENGINE=InnoDB;

CREATE TABLE `cautiondefinitive` (
  `cautionDefinitveRefrence` int NOT NULL AUTO_INCREMENT,
  `marcheReference` int NOT NULL,
  `etatId` int NOT NULL,
  `cautionDefinitveMontant` float,
  `cautionDefinitveNomBanque` varchar(254),
  `cautionDefinitveDateProduction` datetime,
  `cautionDefinitveDateReception` datetime,
  `cautionDefinitveDateInsertionSysteme` datetime,
  `cautionDefinitveType` varchar(45),
  `cautionDefinitivePourcentageDemande` float,
  PRIMARY KEY (`cautionDefinitveRefrence`),
  CONSTRAINT `fk_cautiondefinitive_0` FOREIGN KEY (`marcheReference`) REFERENCES `marche` (`marcheReference`),
  CONSTRAINT `fk_cautiondefinitive_1` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`)
) ENGINE=InnoDB;

CREATE TABLE `cautionprovisoire` (
  `cautionProvisoireReference` int NOT NULL AUTO_INCREMENT,
  `lotReference` int NOT NULL,
  `etatId` int NOT NULL,
  `cautionProvisoireMontant` float,
  `cautionProvisoireDateEffet` datetime,
  `cautionProvisoireDateExpiration` datetime,
  `appelOffreReference` int,
  PRIMARY KEY (`cautionProvisoireReference`),
  CONSTRAINT `fk_cautionprovisoire_0` FOREIGN KEY (`lotReference`, `appelOffreReference`) REFERENCES `lot` (`lotReference`, `appelOffreReference`),
  CONSTRAINT `fk_cautionprovisoire_1` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`)
) ENGINE=InnoDB;

CREATE TABLE `commission` (
  `commissionReference` int NOT NULL AUTO_INCREMENT,
  `etatId` int NOT NULL,
  `commissionIntitule` varchar(254),
  `commissionObjet` varchar(254),
  `commisssionPresidentMatricule` int,
  `commissionDateCreation` datetime,
  `commissionNbrMembres` int,
  PRIMARY KEY (`commissionReference`),
  CONSTRAINT `fk_commission_0` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`)
) ENGINE=InnoDB;

CREATE TABLE `commissionappeloffre` (
  `appelOffreReference` int NOT NULL,
  `commissionReference` int NOT NULL,
  PRIMARY KEY (`appelOffreReference`, `commissionReference`)
) ENGINE=InnoDB;

CREATE TABLE `correspondanceclarification` (
  `correspondanceClrId` int NOT NULL AUTO_INCREMENT,
  `correspondanceclrObjet` varchar(1000),
  `correspondanceclrDescription` varchar(255),
  `correspondanceclrDate` datetime,
  `correspondanceclrEtat` int,
  `correspondanceclrType` varchar(1000),
  `appelOffreId` int,
  PRIMARY KEY (`correspondanceClrId`),
  CONSTRAINT `fk_correspondanceclarification_0` FOREIGN KEY (`appelOffreId`) REFERENCES `appeloffres` (`appeloffresId`)
) ENGINE=InnoDB;

CREATE TABLE `correspondanceclarificationhistorique` (
  `correspondanceclrhisId` int NOT NULL AUTO_INCREMENT,
  `correspondanceclrhisMessage` varchar(1000),
  `correspondanceclrhisOperation` int,
  `correspondanceclrhisDate` date,
  `etatId` int,
  `correspondanceclrId` int,
  PRIMARY KEY (`correspondanceclrhisId`),
  CONSTRAINT `fk_correspondanceclarificationhistorique_0` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`),
  CONSTRAINT `fk_correspondanceclarificationhistorique_1` FOREIGN KEY (`correspondanceclrId`) REFERENCES `correspondanceclarification` (`correspondanceClrId`)
) ENGINE=InnoDB;

CREATE TABLE `critere` (
  `critereId` int NOT NULL AUTO_INCREMENT,
  `operateurId` int,
  `typeCritereId` int NOT NULL,
  `natureCritereId` int NOT NULL,
  `critereLibelle` varchar(254),
  `critereRaccourci` varchar(254),
  `critereTypeElimination` tinyint(1),
  `critereNoteBareme` int,
  `critereValeurLimite` int,
  PRIMARY KEY (`critereId`),
  CONSTRAINT `fk_critere_0` FOREIGN KEY (`operateurId`) REFERENCES `operateur` (`operateurId`),
  CONSTRAINT `fk_critere_1` FOREIGN KEY (`typeCritereId`) REFERENCES `typecritere` (`typeCritereId`),
  CONSTRAINT `fk_critere_2` FOREIGN KEY (`natureCritereId`) REFERENCES `naturecritere` (`natureCritereId`)
) ENGINE=InnoDB;

CREATE TABLE `criterecahierclausefintech` (
  `critereId` int NOT NULL,
  `cahierClausesFinancieresEtTechniquesReference` int NOT NULL,
  `Operateur_id` int,
  `Critere_typeElimination` int,
  `Critere_noteBareme` int,
  `Critere_valeurLimite` int,
  PRIMARY KEY (`critereId`, `cahierClausesFinancieresEtTechniquesReference`),
  CONSTRAINT `fk_criterecahierclausefintech_0` FOREIGN KEY (`cahierClausesFinancieresEtTechniquesReference`) REFERENCES `cahierclausesfinancieresettechniques` (`cahierClausesFinancieresEtTechniquesReference`),
  CONSTRAINT `fk_criterecahierclausefintech_1` FOREIGN KEY (`critereId`) REFERENCES `critere` (`critereId`)
) ENGINE=InnoDB;

CREATE TABLE `criterecahierclausesadministratives` (
  `critereId` int NOT NULL,
  `cahierClausesAdministrativesReference` int NOT NULL,
  `Operateur_id` int,
  `Critere_typeElimination` int,
  `Critere_noteBareme` int,
  `Critere_valeurLimite` int,
  PRIMARY KEY (`critereId`, `cahierClausesAdministrativesReference`),
  CONSTRAINT `fk_criterecahierclausesadministratives_0` FOREIGN KEY (`critereId`) REFERENCES `critere` (`critereId`),
  CONSTRAINT `fk_criterecahierclausesadministratives_1` FOREIGN KEY (`cahierClausesAdministrativesReference`) REFERENCES `cahierclausesadministratives` (`cahierClausesAdministrativesReference`)
) ENGINE=InnoDB;

CREATE TABLE `criterecategoriecritere` (
  `categorieProjetId` int NOT NULL,
  `critereId` int NOT NULL,
  `Operateur_id` int,
  `Critere_typeElimination` int,
  `Critere_noteBareme` int,
  `Critere_valeurLimite` int,
  PRIMARY KEY (`categorieProjetId`, `critereId`),
  CONSTRAINT `fk_criterecategoriecritere_0` FOREIGN KEY (`categorieProjetId`) REFERENCES `categorieprojet` (`categorieProjetId`),
  CONSTRAINT `fk_criterecategoriecritere_1` FOREIGN KEY (`critereId`) REFERENCES `critere` (`critereId`)
) ENGINE=InnoDB;

CREATE TABLE `decomptedefinitif` (
  `decompteDefinitifReference` int NOT NULL AUTO_INCREMENT,
  `marcheReference` int NOT NULL,
  `etatId` int NOT NULL,
  `decompteDefinitifDateReceptionDocument` datetime,
  `decompteDefinitifMontantRegleHT` float,
  `decompteDefinitifMontantRegleTTC` float,
  PRIMARY KEY (`decompteDefinitifReference`),
  CONSTRAINT `fk_decomptedefinitif_0` FOREIGN KEY (`marcheReference`) REFERENCES `marche` (`marcheReference`),
  CONSTRAINT `fk_decomptedefinitif_1` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`)
) ENGINE=InnoDB;

CREATE TABLE `depouillementtechnique` (
  `depouillementTechnique_id` int NOT NULL AUTO_INCREMENT,
  `depouillementTechnique_refAO` int NOT NULL,
  `depouillementTechnique_refLot` int NOT NULL,
  `depouillementTechnique_refSoumissionnaire` int NOT NULL,
  `depouillementTechnique_refSoumission` int NOT NULL,
  `depouillementTechnique_NoteTechnique` float,
  `depouillementTechnique_PourcentageNoteTechnique` float,
  `depouillementTechnique_Etat_Soumission` varchar(45),
  PRIMARY KEY (`depouillementTechnique_id`)
) ENGINE=InnoDB;

CREATE TABLE `detailadministratif` (
  `detailAdministratifReference` int NOT NULL AUTO_INCREMENT,
  `soumissionReference` int NOT NULL,
  `detailAdministratifLibelle` varchar(254),
  `detailAdministratifDescription` varchar(254),
  PRIMARY KEY (`detailAdministratifReference`, `soumissionReference`),
  CONSTRAINT `fk_detailadministratif_0` FOREIGN KEY (`soumissionReference`) REFERENCES `soumission` (`soumissionReference`)
) ENGINE=InnoDB;

CREATE TABLE `detailfinancier` (
  `detailFinancierReference` int NOT NULL AUTO_INCREMENT,
  `soumissionReference` int NOT NULL,
  `detailFinancierLibelle` varchar(254),
  `detailFinancierDescription` varchar(254),
  `detailFinancierMontant` float,
  `detailFinancierRefLot` int,
  PRIMARY KEY (`detailFinancierReference`, `soumissionReference`),
  CONSTRAINT `fk_detailfinancier_0` FOREIGN KEY (`soumissionReference`) REFERENCES `soumission` (`soumissionReference`)
) ENGINE=InnoDB;

CREATE TABLE `detailsoffrefinancier` (
  `detaisOffreFinancierId` int NOT NULL AUTO_INCREMENT,
  `detailsFinancierId` int NOT NULL,
  `tvaId` int NOT NULL,
  `phaseId` int NOT NULL,
  `detaisOffreFinancierValeurTVA` float,
  `detaisOffreFinancierMontantTTC` float,
  `detaisOffreFinancierMontantHT` float,
  `appelOffreId` int,
  `lotId` int,
  `soumissionId` int,
  PRIMARY KEY (`detaisOffreFinancierId`),
  CONSTRAINT `fk_detailsoffrefinancier_0` FOREIGN KEY (`detailsFinancierId`, `soumissionId`) REFERENCES `detailfinancier` (`detailFinancierReference`, `soumissionReference`),
  CONSTRAINT `fk_detailsoffrefinancier_1` FOREIGN KEY (`tvaId`) REFERENCES `tauxtva` (`tauxTVAId`),
  CONSTRAINT `fk_detailsoffrefinancier_2` FOREIGN KEY (`phaseId`, `appelOffreId`, `lotId`) REFERENCES `phase` (`phaseReference`, `appelOffreReference`, `lotReference`)
) ENGINE=InnoDB;

CREATE TABLE `detailtechnique` (
  `detailTechniqueReference` int NOT NULL AUTO_INCREMENT,
  `soumissionReference` int NOT NULL,
  `detailTechniqueLibelle` varchar(254),
  `detailTechniqueDescription` varchar(254),
  `detailTechniqueRefLot` int,
  PRIMARY KEY (`detailTechniqueReference`, `soumissionReference`),
  CONSTRAINT `fk_detailtechnique_0` FOREIGN KEY (`soumissionReference`) REFERENCES `soumission` (`soumissionReference`)
) ENGINE=InnoDB;

CREATE TABLE `devise` (
  `deviseId` int NOT NULL AUTO_INCREMENT,
  `deviseIdentifiant` varchar(254),
  `deviseNom` varchar(254),
  `deviseNbDecimale` int,
  `deviseNomDecimale` varchar(254),
  PRIMARY KEY (`deviseId`)
) ENGINE=InnoDB;

CREATE TABLE `document` (
  `documentId` int NOT NULL AUTO_INCREMENT,
  `documentReference` varchar(100),
  `documentNom` varchar(100),
  `documentObjet` varchar(100),
  `documentCommentaire` varchar(1000),
  `documentType` varchar(100),
  `documentDelegueId` int,
  `documentProprietaire` int,
  `documentDateInsertion` date,
  `documentHierarchique` int,
  `documentSupprime` tinyint(1),
  `documentSupprimeDate` date,
  `documentSupprimeDelegueId` int,
  `documentParent` int,
  `documentNom_AR` varchar(254),
  `documentObjet_AR` varchar(254),
  `documentCommentaire_AR` text,
  `documentType_AR` varchar(100),
  `documentIdDocumentOriginal` int,
  `documentSoumissionnaireblacklist` int,
  `documentSoumissionnaire` int,
  `documentOrdre` int,
  `documentCategorieId` int,
  `documentAppelOffreId` int,
  `documentAppelOffreClarId` int,
  `documentPlainteId` int,
  `correspondanceClrHisId` int,
  PRIMARY KEY (`documentId`),
  CONSTRAINT `fk_document_0` FOREIGN KEY (`documentParent`) REFERENCES `document` (`documentId`),
  CONSTRAINT `fk_document_1` FOREIGN KEY (`documentSoumissionnaireblacklist`) REFERENCES `soumissionnaireblacklist` (`soumissionnaireBlackListId`),
  CONSTRAINT `fk_document_2` FOREIGN KEY (`documentSoumissionnaire`) REFERENCES `soumissionnaire` (`soumissionnaireReference`),
  CONSTRAINT `fk_document_3` FOREIGN KEY (`documentCategorieId`) REFERENCES `documentcategorie` (`documentCategorieId`),
  CONSTRAINT `fk_document_4` FOREIGN KEY (`documentAppelOffreId`) REFERENCES `appeloffres` (`appeloffresId`),
  CONSTRAINT `fk_document_5` FOREIGN KEY (`documentAppelOffreClarId`) REFERENCES `appeloffreclarification` (`appelOffreClarificationId`),
  CONSTRAINT `fk_document_6` FOREIGN KEY (`documentPlainteId`) REFERENCES `historiqueplainte` (`historiquePlainteId`),
  CONSTRAINT `fk_document_7` FOREIGN KEY (`correspondanceClrHisId`) REFERENCES `correspondanceclarificationhistorique` (`correspondanceclrhisId`)
) ENGINE=InnoDB;

CREATE TABLE `documentcategorie` (
  `documentCategorieId` int NOT NULL,
  `documentCategorieLibelle` varchar(255),
  `documentCategorieLibelleAR` varchar(255),
  `documentCategorieDescription` varchar(255),
  `documentCategorieDescriptionAR` varchar(255),
  PRIMARY KEY (`documentCategorieId`)
) ENGINE=InnoDB;

CREATE TABLE `etat` (
  `etatId` int NOT NULL AUTO_INCREMENT,
  `etatLibelle` varchar(254),
  `etatOrdre` int,
  `etatcategorieId` int,
  PRIMARY KEY (`etatId`),
  CONSTRAINT `fk_etat_0` FOREIGN KEY (`etatcategorieId`) REFERENCES `etatcategorie` (`etatcategorieId`)
) ENGINE=InnoDB;

CREATE TABLE `etat_avancement` (
  `etat_avancement_id` int NOT NULL AUTO_INCREMENT,
  `etat_secondaire_id` int,
  `etat_principale_id` int,
  `appeloffreReference` int,
  `etat_avancement_date_changement_etat` varchar(50),
  PRIMARY KEY (`etat_avancement_id`),
  CONSTRAINT `fk_etat_avancement_0` FOREIGN KEY (`etat_secondaire_id`) REFERENCES `etat_secondaire` (`etat_secondaire_id`),
  CONSTRAINT `fk_etat_avancement_1` FOREIGN KEY (`etat_principale_id`) REFERENCES `etat_principale` (`etat_principale_id`),
  CONSTRAINT `fk_etat_avancement_2` FOREIGN KEY (`appeloffreReference`) REFERENCES `appeloffres` (`appeloffresId`)
) ENGINE=InnoDB;

CREATE TABLE `etat_principale` (
  `etat_principale_id` int NOT NULL AUTO_INCREMENT,
  `etat_principale_disgnation` varchar(100),
  `etat_principale_ordre` int,
  PRIMARY KEY (`etat_principale_id`)
) ENGINE=InnoDB;

CREATE TABLE `etat_secondaire` (
  `etat_secondaire_id` int NOT NULL AUTO_INCREMENT,
  `etat_secondaire_disgnation` varchar(100),
  `etat_secondaire_ordre` int,
  PRIMARY KEY (`etat_secondaire_id`)
) ENGINE=InnoDB;

CREATE TABLE `etatcategorie` (
  `etatcategorieId` int NOT NULL AUTO_INCREMENT,
  `etatcategorieLibelle` varchar(45),
  PRIMARY KEY (`etatcategorieId`)
) ENGINE=InnoDB;

CREATE TABLE `evenement` (
  `evenementId` int NOT NULL AUTO_INCREMENT,
  `adminId` int,
  `evenementLibelle` varchar(20),
  `evenementType` varchar(20),
  `evenementDescription` text,
  `evenementSuppression` tinyint(1),
  `typeEvenementId` int NOT NULL,
  PRIMARY KEY (`evenementId`),
  CONSTRAINT `fk_evenement_0` FOREIGN KEY (`adminId`) REFERENCES `admin` (`adminId`),
  CONSTRAINT `fk_evenement_1` FOREIGN KEY (`typeEvenementId`) REFERENCES `typeevenement` (`typeEvenementId`)
) ENGINE=InnoDB;

CREATE TABLE `ficheintervention` (
  `ficheInterventionId` int NOT NULL AUTO_INCREMENT,
  `interventionId` int NOT NULL,
  `ficheInterventionDateInsertion` datetime,
  `ficheInterventionDateIntervention` datetime,
  `ficheInterventionDateDerniereMiseAJour` datetime,
  `ficheInterventionCommentaire` varchar(254),
  `ficheInterventionIntervenant` varchar(45),
  PRIMARY KEY (`ficheInterventionId`),
  CONSTRAINT `fk_ficheintervention_0` FOREIGN KEY (`interventionId`) REFERENCES `intervention` (`interventionId`)
) ENGINE=InnoDB;

CREATE TABLE `fichesuivitechnique` (
  `ficheSuiviTechniqueReference` int NOT NULL AUTO_INCREMENT,
  `lotReference` int NOT NULL,
  `typeFicheSuiviTechniqueId` int NOT NULL,
  `ficheSuiviTechniqueLibelle` varchar(254),
  `ficheSuiviTechniqueObjet` varchar(1000),
  `ficheSuiviTechniqueDateEdition` datetime,
  `ficheSuiviTechniqueReserve` varchar(254),
  `ficheSuiviTechniqueDateInsertion` datetime,
  `appelOffreReference` int,
  `phaseReference` int,
  PRIMARY KEY (`ficheSuiviTechniqueReference`),
  CONSTRAINT `fk_fichesuivitechnique_0` FOREIGN KEY (`phaseReference`, `appelOffreReference`, `lotReference`) REFERENCES `phase` (`phaseReference`, `appelOffreReference`, `lotReference`),
  CONSTRAINT `fk_fichesuivitechnique_1` FOREIGN KEY (`typeFicheSuiviTechniqueId`) REFERENCES `typefichesuivitechnique` (`typeFicheSuiviTechniqueId`)
) ENGINE=InnoDB;

CREATE TABLE `ficheverificationfacture` (
  `ficheVerificationFactureReference` int NOT NULL AUTO_INCREMENT,
  `etatId` int NOT NULL,
  `typeFicheVerificationFactureId` int NOT NULL,
  `ficheVerificationFactureObjet` varchar(1000),
  `ficheVerificationFactureDateEdition` datetime,
  `ficheverificationfactureNumero` varchar(45),
  `ficheverificationfactureIntitule` varchar(254),
  PRIMARY KEY (`ficheVerificationFactureReference`),
  CONSTRAINT `fk_ficheverificationfacture_0` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`),
  CONSTRAINT `fk_ficheverificationfacture_1` FOREIGN KEY (`typeFicheVerificationFactureId`) REFERENCES `typeficheverificationfacture` (`typeFicheVerificationFactureId`)
) ENGINE=InnoDB;

CREATE TABLE `fonction` (
  `fonctionId` int NOT NULL AUTO_INCREMENT,
  `fonctionLibelle` varchar(254),
  PRIMARY KEY (`fonctionId`)
) ENGINE=InnoDB;

CREATE TABLE `formejuridique` (
  `formeJuridiqueId` int NOT NULL AUTO_INCREMENT,
  `formeJuridiqueNom` varchar(254),
  PRIMARY KEY (`formeJuridiqueId`)
) ENGINE=InnoDB;

CREATE TABLE `frequence` (
  `frequenceId` int NOT NULL AUTO_INCREMENT,
  `frequenceLibelle` varchar(30),
  `frequenceDescription` text,
  `frequenceSuppression` tinyint(1),
  PRIMARY KEY (`frequenceId`)
) ENGINE=InnoDB;

CREATE TABLE `gouvernerat` (
  `gouverneratId` int NOT NULL AUTO_INCREMENT,
  `paysId` int,
  `gouverneratLibelle` varchar(254),
  PRIMARY KEY (`gouverneratId`),
  CONSTRAINT `fk_gouvernerat_0` FOREIGN KEY (`paysId`) REFERENCES `pays` (`paysId`)
) ENGINE=InnoDB;

CREATE TABLE `groupe` (
  `groupeReference` int NOT NULL AUTO_INCREMENT,
  `groupeNom` varchar(254),
  PRIMARY KEY (`groupeReference`)
) ENGINE=InnoDB;

CREATE TABLE `groupegnl` (
  `groupeId` int NOT NULL,
  `groupeLibelle` varchar(20),
  `groupeDescription` text,
  `groupeSuppression` tinyint(1),
  PRIMARY KEY (`groupeId`)
) ENGINE=InnoDB;

CREATE TABLE `historiqueplainte` (
  `historiquePlainteId` int NOT NULL AUTO_INCREMENT,
  `historiquePlainteMessage` varchar(1000),
  `historiquePlainteOperation` int,
  `historiquePlainteDate` date,
  `plainteId` int,
  `etatId` int,
  PRIMARY KEY (`historiquePlainteId`),
  CONSTRAINT `fk_historiqueplainte_0` FOREIGN KEY (`plainteId`) REFERENCES `plainte` (`plainteId`),
  CONSTRAINT `fk_historiqueplainte_1` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`)
) ENGINE=InnoDB;

CREATE TABLE `intervention` (
  `interventionId` int NOT NULL AUTO_INCREMENT,
  `statusid` int NOT NULL,
  `periodeGrantieId` int NOT NULL,
  `prioriteId` int NOT NULL,
  `interventionLibelle` varchar(45),
  `interventionObjet` varchar(45),
  `interventionDateDemande` date NOT NULL,
  `interventionDateDerniereMiseAJour` date NOT NULL,
  `interventionDemandeur` varchar(45) NOT NULL,
  `typeInterventionId` int NOT NULL,
  PRIMARY KEY (`interventionId`),
  CONSTRAINT `fk_intervention_0` FOREIGN KEY (`statusid`) REFERENCES `status` (`statusId`),
  CONSTRAINT `fk_intervention_1` FOREIGN KEY (`periodeGrantieId`) REFERENCES `periodegrantie` (`periodeGrantieId`),
  CONSTRAINT `fk_intervention_2` FOREIGN KEY (`prioriteId`) REFERENCES `priorite` (`prioriteId`)
) ENGINE=InnoDB;

CREATE TABLE `lettre` (
  `lettreReference` int NOT NULL AUTO_INCREMENT,
  `typeLettreId` int NOT NULL,
  `lettreDateEnvoi` datetime,
  `lettreDelais` int,
  `lettreObjet` varchar(254),
  `lettreCode` varchar(254),
  `lettreCategorie` varchar(254),
  `lettreDateReponseSoumissionnaire` datetime,
  PRIMARY KEY (`lettreReference`),
  CONSTRAINT `fk_lettre_0` FOREIGN KEY (`typeLettreId`) REFERENCES `typelettre` (`typeLettreId`)
) ENGINE=InnoDB;

CREATE TABLE `ligneficheverificationfacture` (
  `ligneFicheVerificationFactureReference` int NOT NULL AUTO_INCREMENT,
  `appelOffreReference` int NOT NULL,
  `ficheVerificationFactureReference` int NOT NULL,
  `ligneFicheVerificationFactureDesignation` varchar(1000),
  `ligneFicheVerificationFactureMontant` float,
  `ligneFicheVerificationFacturePhaseMontantHT` float,
  `ligneFicheVerificationFacturePhaseMontantTVA` float,
  `ligneFicheVerificationFacturePhaseMontantTTC` float,
  `ligneFicheVerificationFacturePhaseMontantRetenueGarantieHT` float,
  `ligneFicheVerificationFacturePhaseMontantRetenueGarantieTVA` float,
  `ligneFicheVerificationFacturePhaseMontantRetenueGarantieTTC` float,
  `ligneFicheVerificationFacturePhaseMontantRetenueTVASource` float,
  `ligneFicheVerificationFacturePhaseMontantRetenueImportSource` float,
  `ligneficheverificationfacturePhaseMontantBrutSansRetenueHT` float,
  `ligneficheverificationfacturePhaseMontantBrutSansRetenueTVA` float,
  `ligneficheverificationfacturePhaseMontantBrutSansRetenueTTC` float,
  `ligneficheverificationfacturePhasePourcentagePaiement` float,
  `ligneficheverificationfacturePhasePourcentageTVA` float,
  `ligneficheverificationfactureCategorie` varchar(45),
  `lotReference` int,
  `phaseReference` int,
  PRIMARY KEY (`ligneFicheVerificationFactureReference`),
  CONSTRAINT `fk_ligneficheverificationfacture_0` FOREIGN KEY (`phaseReference`, `appelOffreReference`, `lotReference`) REFERENCES `phase` (`phaseReference`, `appelOffreReference`, `lotReference`),
  CONSTRAINT `fk_ligneficheverificationfacture_1` FOREIGN KEY (`ficheVerificationFactureReference`) REFERENCES `ficheverificationfacture` (`ficheVerificationFactureReference`)
) ENGINE=InnoDB;

CREATE TABLE `logaccess` (
  `logAccessId` int NOT NULL AUTO_INCREMENT,
  `logAccessDateAccees` datetime,
  `logAccessUser` varchar(254),
  PRIMARY KEY (`logAccessId`)
) ENGINE=InnoDB;

CREATE TABLE `logvariable` (
  `logId` int NOT NULL,
  `variableId` int NOT NULL,
  PRIMARY KEY (`logId`, `variableId`)
) ENGINE=InnoDB;

CREATE TABLE `lot` (
  `lotReference` int NOT NULL AUTO_INCREMENT,
  `appelOffreReference` int NOT NULL,
  `cahierClausesFinancieresEtTechniquesReference` int,
  `reglementReference` int,
  `marcheReference` int,
  `etatId` int NOT NULL,
  `secteurActiviteeId` int NOT NULL,
  `tauxTVAId` int NOT NULL,
  `lotNumOrdre` int,
  `lotCode` varchar(254),
  `lotLibelle` varchar(254),
  `lotDureeExecution` smallint,
  `lotDateReceptionProvisoire` datetime,
  `lotDateReceptionDefinitive` datetime,
  `lotEtatRetenueGarantie` varchar(254),
  `lotDateExecution` datetime,
  `lotMontantHT` float,
  `lotMontantTTC` float,
  `lotNombrePhases` int,
  `lotDureeGarantie` smallint,
  `lotDateNotification` datetime,
  `lotEtatTechnique` varchar(254),
  `lotEtatFinancier` varchar(254),
  `lotTotalPenaliteRetard` float,
  `lotObjet` varchar(254),
  `lotPourcenntageNoteTechnique` float,
  `lotAvancePourcentage` float,
  `lotRetenueDeGarantiePourcentage` float,
  `lotRetenueTVASourcePourcentage` float,
  `lotRetenueImpotSocietePourcentage` float,
  `contratDureeGarantie` int,
  `lotType` varchar(45),
  `lotMontantHTMarcheAttribue` float,
  `lotMontantTTCMarcheAttribue` float,
  `lotTypeMontant` varchar(45),
  PRIMARY KEY (`lotReference`, `appelOffreReference`),
  CONSTRAINT `fk_lot_0` FOREIGN KEY (`cahierClausesFinancieresEtTechniquesReference`) REFERENCES `cahierclausesfinancieresettechniques` (`cahierClausesFinancieresEtTechniquesReference`),
  CONSTRAINT `fk_lot_1` FOREIGN KEY (`reglementReference`) REFERENCES `reglement` (`reglementReference`),
  CONSTRAINT `fk_lot_2` FOREIGN KEY (`marcheReference`) REFERENCES `marche` (`marcheReference`),
  CONSTRAINT `fk_lot_3` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`),
  CONSTRAINT `fk_lot_4` FOREIGN KEY (`appelOffreReference`) REFERENCES `appeloffres` (`appeloffresId`),
  CONSTRAINT `fk_lot_5` FOREIGN KEY (`secteurActiviteeId`) REFERENCES `secteuractivitee` (`secteurActiviteeId`),
  CONSTRAINT `fk_lot_6` FOREIGN KEY (`tauxTVAId`) REFERENCES `tauxtva` (`tauxTVAId`)
) ENGINE=InnoDB;

CREATE TABLE `marche` (
  `marcheReference` int NOT NULL AUTO_INCREMENT,
  `etatId` int NOT NULL,
  `motifId` int,
  `natureId` int NOT NULL,
  `marcheLibelle` varchar(254),
  `marcheDateSignatureSoumissionnaire` datetime,
  `marcheDateInsertionSysteme` datetime,
  `marcheNombreLots` int,
  `marcheDateResiliation` datetime,
  `marcheObjetResiliation` varchar(500),
  `marcheContratCode` varchar(100),
  `marcheObjetContrat` varchar(500),
  `marcheDateSignatureMaitreOuvrage` datetime,
  `marcheMontantTTC` float,
  `marcheAvenantMaxPourcentage` float,
  `marchePenaliteRetardPourcentageJournalier` float,
  `marchePenaliteRetardPlafond` float,
  `marcheModeRembourssementAvance` float,
  `marcheMontantHTMarcheAttribue` float,
  `marcheMontantTTCMarcheAttribue` float,
  PRIMARY KEY (`marcheReference`),
  CONSTRAINT `fk_marche_0` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`),
  CONSTRAINT `fk_marche_1` FOREIGN KEY (`motifId`) REFERENCES `motif` (`motifId`),
  CONSTRAINT `fk_marche_2` FOREIGN KEY (`natureId`) REFERENCES `nature` (`natureId`)
) ENGINE=InnoDB;

CREATE TABLE `message` (
  `messageId` int NOT NULL,
  `notificationId` int,
  `messageTexte` text,
  `messageSuppression` tinyint(1),
  PRIMARY KEY (`messageId`),
  CONSTRAINT `fk_message_0` FOREIGN KEY (`notificationId`) REFERENCES `notification` (`notificationId`)
) ENGINE=InnoDB;

CREATE TABLE `methode` (
  `methodeId` int NOT NULL AUTO_INCREMENT,
  `methodeLibelle` varchar(45),
  `methodeDescription` text,
  `methodeSuppression` tinyint(1),
  PRIMARY KEY (`methodeId`)
) ENGINE=InnoDB;

CREATE TABLE `modereglement` (
  `modeReglementId` int NOT NULL AUTO_INCREMENT,
  `modeReglementLibelle` varchar(254),
  PRIMARY KEY (`modeReglementId`)
) ENGINE=InnoDB;

CREATE TABLE `motif` (
  `motifId` int NOT NULL AUTO_INCREMENT,
  `motifLibelle` varchar(254),
  `motifCategorie` varchar(254),
  `motifDescription` varchar(254),
  PRIMARY KEY (`motifId`)
) ENGINE=InnoDB;

CREATE TABLE `nature` (
  `natureId` int NOT NULL AUTO_INCREMENT,
  `natureLibelle` varchar(254),
  `natureCategorie` varchar(254),
  `natureDescription` varchar(254),
  PRIMARY KEY (`natureId`)
) ENGINE=InnoDB;

CREATE TABLE `naturecritere` (
  `natureCritereId` int NOT NULL AUTO_INCREMENT,
  `natureCritereLibelle` varchar(254),
  `natureCritereDescription` int,
  PRIMARY KEY (`natureCritereId`)
) ENGINE=InnoDB;

CREATE TABLE `notification` (
  `notificationId` int NOT NULL AUTO_INCREMENT,
  `evenementId` int,
  `notificationLibelle` varchar(20),
  `notificationDescription` text,
  `notificationActivation` tinyint(1),
  `notificationSuppression` tinyint(1),
  `notificationNomVariable` varchar(255),
  PRIMARY KEY (`notificationId`),
  CONSTRAINT `fk_notification_0` FOREIGN KEY (`evenementId`) REFERENCES `evenement` (`evenementId`)
) ENGINE=InnoDB;

CREATE TABLE `notificationvariable` (
  `notificationId` int NOT NULL,
  `variableId` int NOT NULL,
  PRIMARY KEY (`notificationId`, `variableId`)
) ENGINE=InnoDB;

CREATE TABLE `operateur` (
  `operateurId` int NOT NULL AUTO_INCREMENT,
  `operateurNom` varchar(254),
  PRIMARY KEY (`operateurId`)
) ENGINE=InnoDB;

CREATE TABLE `ordreservice` (
  `ordreServiceReference` int NOT NULL AUTO_INCREMENT,
  `lotReference` int NOT NULL,
  `ordreServiceLibelle` varchar(254),
  `ordreServiceDateDebut` datetime,
  `ordreServiceType` varchar(254),
  `ordreServiceDureeReelleInterruption` int,
  `ordreServiceDateEdition` datetime,
  `appelOffreReference` int,
  `phaseReference` int,
  PRIMARY KEY (`ordreServiceReference`),
  CONSTRAINT `fk_ordreservice_0` FOREIGN KEY (`phaseReference`, `appelOffreReference`, `lotReference`) REFERENCES `phase` (`phaseReference`, `appelOffreReference`, `lotReference`)
) ENGINE=InnoDB;

CREATE TABLE `parametre` (
  `parametreId` int NOT NULL AUTO_INCREMENT,
  `evenementId` int NOT NULL,
  `parametreActivation` tinyint(1),
  PRIMARY KEY (`parametreId`),
  CONSTRAINT `fk_parametre_0` FOREIGN KEY (`evenementId`) REFERENCES `evenement` (`evenementId`)
) ENGINE=InnoDB;

CREATE TABLE `pays` (
  `paysId` int NOT NULL AUTO_INCREMENT,
  `deviseId` int,
  `paysCode` varchar(254),
  `paysLibelle` varchar(254),
  PRIMARY KEY (`paysId`),
  CONSTRAINT `fk_pays_0` FOREIGN KEY (`deviseId`) REFERENCES `devise` (`deviseId`)
) ENGINE=InnoDB;

CREATE TABLE `periodegrantie` (
  `periodeGrantieId` int NOT NULL AUTO_INCREMENT,
  `lotId` int NOT NULL,
  `periodeGrantieLibelle` varchar(254),
  `periodeGrantieObjet` varchar(254),
  `periodeGrantieDateDemarage` date,
  `periodeGrantieDuree` int,
  `appelOffreId` int,
  PRIMARY KEY (`periodeGrantieId`),
  CONSTRAINT `fk_periodegrantie_0` FOREIGN KEY (`lotId`, `appelOffreId`) REFERENCES `lot` (`lotReference`, `appelOffreReference`)
) ENGINE=InnoDB;

CREATE TABLE `phase` (
  `phaseReference` int NOT NULL AUTO_INCREMENT,
  `appelOffreReference` int NOT NULL,
  `lotReference` int NOT NULL,
  `tauxTVAId` int NOT NULL,
  `phaseNumOrdre` int,
  `phaseCode` varchar(254),
  `phaseLibelle` varchar(254),
  `phasePourcentagePaiement` float,
  `phaseMontantHT` float,
  `phaseMontantTTC` float,
  `phaseDateValidationReelle` datetime,
  `phaseDateDemarrage` datetime,
  `phaseEtatTechnique` varchar(254),
  `phaseEtatFinancier` varchar(254),
  `phaseObjet` varchar(254),
  `etatId` int NOT NULL,
  `phasePenaliteRetardMontantTotal` float,
  `phaseAvancementTravauxPourcentage` float,
  `phasePenaliteRetardNombreJours` float,
  `phasePourcentagePaiementAcompte` float,
  `phaseMontantHTMarcheAttribue` float,
  `phaseMontantTTCMarcheAttribue` float,
  `phaseDureeExecution` smallint,
  `phaseDateValidationSystem` datetime,
  `phaseDateFinalisationReelle` datetime,
  `phaseDateFinalisationSystem` datetime,
  PRIMARY KEY (`phaseReference`, `appelOffreReference`, `lotReference`),
  CONSTRAINT `fk_phase_0` FOREIGN KEY (`tauxTVAId`) REFERENCES `tauxtva` (`tauxTVAId`),
  CONSTRAINT `fk_phase_1` FOREIGN KEY (`lotReference`, `appelOffreReference`) REFERENCES `lot` (`lotReference`, `appelOffreReference`),
  CONSTRAINT `fk_phase_2` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`)
) ENGINE=InnoDB;

CREATE TABLE `plainte` (
  `plainteId` int NOT NULL AUTO_INCREMENT,
  `plainteObjet` varchar(254),
  `plainteDescription` varchar(254),
  `plainteDate` datetime,
  `plainteAoReference` int,
  `plainteSoumissionaireReference` int,
  `categoriePlainteId` int,
  `etat` int,
  PRIMARY KEY (`plainteId`),
  CONSTRAINT `fk_plainte_0` FOREIGN KEY (`plainteAoReference`) REFERENCES `appeloffres` (`appeloffresId`),
  CONSTRAINT `fk_plainte_1` FOREIGN KEY (`plainteSoumissionaireReference`) REFERENCES `soumissionnaire` (`soumissionnaireReference`),
  CONSTRAINT `fk_plainte_2` FOREIGN KEY (`categoriePlainteId`) REFERENCES `categorieplainte` (`categoriePlainteId`)
) ENGINE=InnoDB;

CREATE TABLE `plaintereponsemotif` (
  `plainteReponseMotifId` int NOT NULL AUTO_INCREMENT,
  `plainteReponseMotifLibelle` varchar(255),
  `plainteReponseMotifDescription` varchar(255),
  PRIMARY KEY (`plainteReponseMotifId`)
) ENGINE=InnoDB;

CREATE TABLE `priorite` (
  `prioriteId` int NOT NULL AUTO_INCREMENT,
  `prioritelibelle` varchar(45) NOT NULL,
  `prioriteOrdre` int,
  PRIMARY KEY (`prioriteId`)
) ENGINE=InnoDB;

CREATE TABLE `pv` (
  `pvReference` int NOT NULL AUTO_INCREMENT,
  `typePVId` int NOT NULL,
  `appelOffreReference` int NOT NULL,
  `pvLibelle` varchar(254),
  `pvDateSignature` datetime,
  `pvDateInsertion` datetime,
  `pvDescription` varchar(500),
  `lotReference` int,
  PRIMARY KEY (`pvReference`),
  CONSTRAINT `fk_pv_0` FOREIGN KEY (`typePVId`) REFERENCES `typepv` (`typePVId`),
  CONSTRAINT `fk_pv_1` FOREIGN KEY (`lotReference`, `appelOffreReference`) REFERENCES `lot` (`lotReference`, `appelOffreReference`)
) ENGINE=InnoDB;

CREATE TABLE `pvmarche` (
  `pvReference` int NOT NULL AUTO_INCREMENT,
  `marcheId` int NOT NULL,
  `typePVId` int NOT NULL,
  `pvLibelle` varchar(100),
  `pvDateSignature` datetime,
  `pvDateInsertion` datetime,
  `pvDescription` varchar(254),
  PRIMARY KEY (`pvReference`),
  CONSTRAINT `fk_pvmarche_0` FOREIGN KEY (`marcheId`) REFERENCES `marche` (`marcheReference`),
  CONSTRAINT `fk_pvmarche_1` FOREIGN KEY (`typePVId`) REFERENCES `typepv` (`typePVId`)
) ENGINE=InnoDB;

CREATE TABLE `reglement` (
  `reglementReference` int NOT NULL AUTO_INCREMENT,
  `reglementMontantHT` float,
  `reglementMontantTTC` float,
  `factureReference` varchar(254),
  PRIMARY KEY (`reglementReference`)
) ENGINE=InnoDB;

CREATE TABLE `resultat` (
  `resultatReference` int NOT NULL AUTO_INCREMENT,
  `soumissionReference` int NOT NULL,
  `resultatType` varchar(254),
  `resultatEtat` varchar(254),
  `resultatNote` float,
  `resultatReferenceLot` int,
  PRIMARY KEY (`resultatReference`),
  CONSTRAINT `fk_resultat_0` FOREIGN KEY (`soumissionReference`) REFERENCES `soumission` (`soumissionReference`)
) ENGINE=InnoDB;

CREATE TABLE `sauvegardehistorique` (
  `sauvegardeHistoriqueId` int NOT NULL AUTO_INCREMENT,
  `sauvegardeHistoriqueDate` date,
  `sauvegardeHistoriqueNomFichier` text,
  PRIMARY KEY (`sauvegardeHistoriqueId`)
) ENGINE=InnoDB;

CREATE TABLE `secteuractivite` (
  `secteurActiviteId` int NOT NULL AUTO_INCREMENT,
  `secteurActiviteLibelle` varchar(255),
  `secteurActiviteDescription` varchar(255),
  `etatId` int,
  PRIMARY KEY (`secteurActiviteId`),
  CONSTRAINT `fk_secteuractivite_0` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`)
) ENGINE=InnoDB;

CREATE TABLE `secteuractivitee` (
  `secteurActiviteeId` int NOT NULL AUTO_INCREMENT,
  `secteurActiviteeLibelle` varchar(254),
  PRIMARY KEY (`secteurActiviteeId`)
) ENGINE=InnoDB;

CREATE TABLE `societe` (
  `societeId` int NOT NULL,
  `societeVariable` varchar(254),
  `societeValeur` int,
  `societeLibelle` varchar(254),
  `societeDescription` varchar(255),
  `societeAdresseSiegeSocial` varchar(254),
  `societeCodeDouane` varchar(254),
  `societeMatricule` varchar(254),
  `societeMatriculeFiscale` varchar(254),
  `societeOrganismeParent` varchar(254),
  `societeRaisonSociale` varchar(254),
  PRIMARY KEY (`societeId`)
) ENGINE=InnoDB;

CREATE TABLE `soumission` (
  `soumissionReference` int NOT NULL AUTO_INCREMENT,
  `etatId` int NOT NULL,
  `lettreReference` int,
  `appelOffreReference` int NOT NULL,
  `soumissionnaireReference` int NOT NULL,
  `motifId` int,
  `soumissionCommentaire` varchar(254),
  `soumissionMotifRefusAutre` varchar(254),
  `soumissionMoyenneGenerale` float,
  `soumissionMoyenneTechnique` float,
  `soumissionMoyenneFinanciere` float,
  `soumissionMoyennePonderee` float,
  `soumissionRefLot` int,
  `soumissionEtatDepouillementAdministratif` varchar(10),
  `soumissionEtatDepouillementFinanciere` varchar(10),
  `soumissionEtatDepouillementTechnique` varchar(10),
  `soumissionEtatGlobal` varchar(10),
  PRIMARY KEY (`soumissionReference`),
  CONSTRAINT `fk_soumission_0` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`),
  CONSTRAINT `fk_soumission_1` FOREIGN KEY (`lettreReference`) REFERENCES `lettre` (`lettreReference`),
  CONSTRAINT `fk_soumission_2` FOREIGN KEY (`appelOffreReference`) REFERENCES `appeloffres` (`appeloffresId`),
  CONSTRAINT `fk_soumission_3` FOREIGN KEY (`soumissionnaireReference`) REFERENCES `soumissionnaire` (`soumissionnaireReference`),
  CONSTRAINT `fk_soumission_4` FOREIGN KEY (`motifId`) REFERENCES `motif` (`motifId`)
) ENGINE=InnoDB;

CREATE TABLE `soumissiondocument` (
  `soumissionDocumentId` int NOT NULL AUTO_INCREMENT,
  `soumissionDocumentReference` varchar(100),
  `soumissionDocumentNom` varchar(100),
  `soumissionDocumentObjet` varchar(100),
  `soumissionDocumentCommentaire` varchar(1000),
  `soumissionDocumentType` varchar(100),
  `soumissionDocumentDelegueId` int,
  `soumissionDocumentProprietaire` int,
  `soumissionDocumentDateInsertion` datetime,
  `soumissionDocumentSupprime` tinyint(1),
  `soumissionDocumentSupprimeDate` date,
  `soumissionDocumentSupprimeDelegueId` int,
  `soumissionDocumentParent` int,
  `soumissionDocumentNom_AR` varchar(254),
  `soumissionDocumentObjet_AR` varchar(254),
  `soumissionDocumentCommentaire_AR` text,
  `soumissionDocumentType_AR` varchar(100),
  `soumissionDocumentIdDocumentOriginal` int,
  `soumissionReference` int,
  `soumissionDocumentTypeReference` int,
  PRIMARY KEY (`soumissionDocumentId`),
  CONSTRAINT `fk_soumissiondocument_0` FOREIGN KEY (`soumissionDocumentParent`) REFERENCES `soumissiondocument` (`soumissionDocumentId`),
  CONSTRAINT `fk_soumissiondocument_1` FOREIGN KEY (`soumissionReference`) REFERENCES `soumission` (`soumissionReference`),
  CONSTRAINT `fk_soumissiondocument_2` FOREIGN KEY (`soumissionDocumentTypeReference`) REFERENCES `soumissiondocumenttype` (`soumissionDocumentTypeReference`)
) ENGINE=InnoDB;

CREATE TABLE `soumissiondocumenttype` (
  `soumissionDocumentTypeReference` int NOT NULL AUTO_INCREMENT,
  `soumissionDocumentTypeLibelle` varchar(100),
  `soumissionDocumentTypeDescription` varchar(100),
  PRIMARY KEY (`soumissionDocumentTypeReference`)
) ENGINE=InnoDB;

CREATE TABLE `soumissionnaire` (
  `soumissionnaireReference` int NOT NULL AUTO_INCREMENT,
  `fonctionId` int,
  `formeJuridiqueId` int,
  `soumissionnaireRaisonSociale` varchar(254),
  `soumissionnaireCapital` float,
  `soumissionnaireMatriculeFiscale` varchar(254),
  `soumissionnaireAdresseSiegeSocial` varchar(254),
  `soumissionnaireAffiliationCNSS` varchar(254),
  `soumissionnaireNumeroRIB` varchar(254),
  `soumissionnaireLieuOuvertureCompte` varchar(254),
  `soumissionnaireAnneeCreation` date,
  `soumissionnaireIdentifiant` varchar(254),
  `soumissionnaireNom` varchar(254),
  `soumissionnairePrenom` varchar(254),
  `soumissionnaireTelEntreprise` varchar(10),
  `soumissionnaireFax` varchar(10),
  `soumissionnaireMailEntreprise` varchar(250),
  `soumissionnaireSiteWeb` varchar(250),
  `soumissionnaireTitre` varchar(250),
  `soumissionnaireMailRep` varchar(250),
  `soumissionnaireTel` varchar(10),
  `typeMarche` int,
  `etatId` int,
  `soumissionnaireGouvernorat` int,
  `soumissionnaireEtatCompte` int,
  `soumissionnaireVille` int,
  `soumissionnairePays` int,
  `soumissionnaireNumeroRegistreCommerce` varchar(45),
  `soumissionnaireCodePostalId` int,
  `soumissionnaireAutreAdresse` varchar(255),
  PRIMARY KEY (`soumissionnaireReference`),
  CONSTRAINT `fk_soumissionnaire_0` FOREIGN KEY (`fonctionId`) REFERENCES `fonction` (`fonctionId`),
  CONSTRAINT `fk_soumissionnaire_1` FOREIGN KEY (`formeJuridiqueId`) REFERENCES `formejuridique` (`formeJuridiqueId`),
  CONSTRAINT `fk_soumissionnaire_2` FOREIGN KEY (`typeMarche`) REFERENCES `typemarche` (`typeMarcheId`),
  CONSTRAINT `fk_soumissionnaire_3` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`),
  CONSTRAINT `fk_soumissionnaire_4` FOREIGN KEY (`soumissionnaireGouvernorat`) REFERENCES `gouvernerat` (`gouverneratId`),
  CONSTRAINT `fk_soumissionnaire_5` FOREIGN KEY (`soumissionnaireEtatCompte`) REFERENCES `etat` (`etatId`),
  CONSTRAINT `fk_soumissionnaire_6` FOREIGN KEY (`soumissionnaireVille`) REFERENCES `ville` (`villeId`),
  CONSTRAINT `fk_soumissionnaire_7` FOREIGN KEY (`soumissionnairePays`) REFERENCES `pays` (`paysId`)
) ENGINE=InnoDB;

CREATE TABLE `soumissionnaireblacklist` (
  `soumissionnaireBlackListId` int NOT NULL AUTO_INCREMENT,
  `soumissionnaireBlackListDateDebut` date,
  `soumissionnaireBlackListDateFin` date,
  `blackListeMotiftId` int,
  `soumissionnaireBlackListDecision` varchar(1000),
  `soumissionnaireId` int,
  PRIMARY KEY (`soumissionnaireBlackListId`),
  CONSTRAINT `fk_soumissionnaireblacklist_0` FOREIGN KEY (`blackListeMotiftId`) REFERENCES `blacklistemotif` (`blackListeMotiftId`),
  CONSTRAINT `fk_soumissionnaireblacklist_1` FOREIGN KEY (`soumissionnaireId`) REFERENCES `soumissionnaire` (`soumissionnaireReference`)
) ENGINE=InnoDB;

CREATE TABLE `soumissionnairetypemarche` (
  `soumissionnaireTypeMarcheId` int NOT NULL AUTO_INCREMENT,
  `soumissionnaireId` int NOT NULL,
  `typeMarcheId` int NOT NULL,
  PRIMARY KEY (`soumissionnaireTypeMarcheId`),
  CONSTRAINT `fk_soumissionnairetypemarche_0` FOREIGN KEY (`soumissionnaireId`) REFERENCES `soumissionnaire` (`soumissionnaireReference`),
  CONSTRAINT `fk_soumissionnairetypemarche_1` FOREIGN KEY (`typeMarcheId`) REFERENCES `typemarche` (`typeMarcheId`)
) ENGINE=InnoDB;

CREATE TABLE `status` (
  `statusId` int NOT NULL AUTO_INCREMENT,
  `statusLibelle` varchar(45) NOT NULL,
  PRIMARY KEY (`statusId`)
) ENGINE=InnoDB;

CREATE TABLE `tauxtva` (
  `tauxTVAId` int NOT NULL AUTO_INCREMENT,
  `tauxTVAValeur` float,
  PRIMARY KEY (`tauxTVAId`)
) ENGINE=InnoDB;

CREATE TABLE `templatelog` (
  `templateLogId` int NOT NULL AUTO_INCREMENT,
  `logId` int,
  `templateLogLibelle` varchar(20),
  `templateLogDescription` text,
  `templateLogSuppression` tinyint(1),
  `templateLogVariable` text,
  PRIMARY KEY (`templateLogId`),
  CONSTRAINT `fk_templatelog_0` FOREIGN KEY (`logId`) REFERENCES `xtelog` (`logId`)
) ENGINE=InnoDB;

CREATE TABLE `templatenotification` (
  `templateNotificationId` int NOT NULL AUTO_INCREMENT,
  `notificationId` int,
  `templateNotificationLibelle` varchar(50),
  `templateNotificationDescription` text,
  `templateNotificationObjet` varchar(20),
  `templateNotificationSuppression` tinyint(1),
  `templateNotificationMessage` text,
  PRIMARY KEY (`templateNotificationId`),
  CONSTRAINT `fk_templatenotification_0` FOREIGN KEY (`notificationId`) REFERENCES `notification` (`notificationId`)
) ENGINE=InnoDB;

CREATE TABLE `trace` (
  `traceId` int NOT NULL AUTO_INCREMENT,
  `logId` int,
  `traceTexte` text,
  `traceSuppression` tinyint(1),
  `userTexte` varchar(256),
  `dateTexte` varchar(256),
  `typelog` varchar(256),
  PRIMARY KEY (`traceId`),
  CONSTRAINT `fk_trace_0` FOREIGN KEY (`logId`) REFERENCES `xtelog` (`logId`)
) ENGINE=InnoDB;

CREATE TABLE `typecahierdescharges` (
  `typeCahierDesChargesId` int NOT NULL AUTO_INCREMENT,
  `typeCahierDesChargesDescription` varchar(254),
  `typeCahierDesChargesCode` varchar(254),
  PRIMARY KEY (`typeCahierDesChargesId`)
) ENGINE=InnoDB;

CREATE TABLE `typecritere` (
  `typeCritereId` int NOT NULL AUTO_INCREMENT,
  `typeCritereNom` varchar(254),
  `typeCritereDescription` varchar(254),
  PRIMARY KEY (`typeCritereId`)
) ENGINE=InnoDB;

CREATE TABLE `typeevenement` (
  `typeEvenementId` int NOT NULL AUTO_INCREMENT,
  `typeEvenementLibelle` varchar(254),
  PRIMARY KEY (`typeEvenementId`)
) ENGINE=InnoDB;

CREATE TABLE `typefichesuivitechnique` (
  `typeFicheSuiviTechniqueId` int NOT NULL AUTO_INCREMENT,
  `typeFicheSuiviTechniqueLibelle` varchar(254),
  PRIMARY KEY (`typeFicheSuiviTechniqueId`)
) ENGINE=InnoDB;

CREATE TABLE `typeficheverificationfacture` (
  `typeFicheVerificationFactureId` int NOT NULL AUTO_INCREMENT,
  `typeFicheVerificationFactureLibelle` varchar(254),
  PRIMARY KEY (`typeFicheVerificationFactureId`)
) ENGINE=InnoDB;

CREATE TABLE `typeintervention` (
  `typeInterventionId` int NOT NULL AUTO_INCREMENT,
  `typeInterventionLibelle` varchar(45),
  PRIMARY KEY (`typeInterventionId`)
) ENGINE=InnoDB;

CREATE TABLE `typelettre` (
  `typeLettreId` int NOT NULL AUTO_INCREMENT,
  `typeLettreLibelle` varchar(254),
  PRIMARY KEY (`typeLettreId`)
) ENGINE=InnoDB;

CREATE TABLE `typemarche` (
  `typeMarcheId` int NOT NULL AUTO_INCREMENT,
  `typeMarcheLibelle` varchar(255),
  `typeMarcheDescription` varchar(255),
  `etatId` int,
  `typeMarcheAcronyme` varchar(255),
  `typeMarcheOrdre` int,
  PRIMARY KEY (`typeMarcheId`),
  CONSTRAINT `fk_typemarche_0` FOREIGN KEY (`etatId`) REFERENCES `etat` (`etatId`)
) ENGINE=InnoDB;

CREATE TABLE `typepv` (
  `typePVId` int NOT NULL AUTO_INCREMENT,
  `typePVNom` varchar(254),
  `typePVCategorie` varchar(254),
  `typePVDescription` varchar(254),
  PRIMARY KEY (`typePVId`)
) ENGINE=InnoDB;

CREATE TABLE `user` (
  `userId` int NOT NULL AUTO_INCREMENT,
  `userNom` varchar(20),
  `userLogin` varchar(20),
  `MotDePasse` varchar(20),
  `userCIN` varchar(10),
  `userAdresse` varchar(50),
  `userMail` varchar(50),
  `userTelephone` int,
  `userSupression` tinyint(1),
  PRIMARY KEY (`userId`)
) ENGINE=InnoDB;

CREATE TABLE `utilisateurs` (
  `utilisateursMatricule` int NOT NULL,
  `utilisateursNom` varchar(254),
  `utilisateursPrenom` varchar(254),
  `utilisateursAdresse` varchar(254),
  `utilisateursTelephone` int,
  `utilisateursLogin` varchar(254),
  `utilisateursMotDePasse` varchar(254),
  PRIMARY KEY (`utilisateursMatricule`)
) ENGINE=InnoDB;

CREATE TABLE `utilisateurscommission` (
  `utilisateursMatricule` int NOT NULL,
  `commissionReference` int NOT NULL,
  PRIMARY KEY (`utilisateursMatricule`, `commissionReference`)
) ENGINE=InnoDB;

CREATE TABLE `variables` (
  `variablesId` int NOT NULL AUTO_INCREMENT,
  `variablesLibelle` varchar(254),
  `variablesValeur` float,
  `variablesSymbole` varchar(10),
  `variablesContenu` varchar(500),
  `variablesOrdre` int,
  PRIMARY KEY (`variablesId`)
) ENGINE=InnoDB;

CREATE TABLE `variablesappeloffres` (
  `variablesAppelOffresId` int NOT NULL AUTO_INCREMENT,
  `appelOffresId` int NOT NULL,
  `variablesAppelOffresOrdre` int,
  `variablesAppelOffresLibelle` varchar(254),
  `variablesAppelOffresValeur` float,
  `variablesAppelOffresSymbole` varchar(20),
  `variablesAppelOffresContenu` text,
  PRIMARY KEY (`variablesAppelOffresId`),
  CONSTRAINT `fk_variablesappeloffres_0` FOREIGN KEY (`appelOffresId`) REFERENCES `appeloffres` (`appeloffresId`)
) ENGINE=InnoDB;

CREATE TABLE `variableslog` (
  `variableId` int NOT NULL AUTO_INCREMENT,
  `variableLibelle` varchar(20),
  `variableDescription` text,
  `variableSuppression` tinyint(1),
  `variableValeur` text,
  PRIMARY KEY (`variableId`)
) ENGINE=InnoDB;

CREATE TABLE `variablesnotification` (
  `variableId` int NOT NULL AUTO_INCREMENT,
  `variableLibelle` varchar(20),
  `variableDescription` text,
  `variableSuppression` tinyint(1),
  `variableValeur` text,
  PRIMARY KEY (`variableId`)
) ENGINE=InnoDB;

CREATE TABLE `variablestemplate` (
  `variablesId` int NOT NULL AUTO_INCREMENT,
  `variablesLibelle` varchar(254),
  `variablesValeur` float,
  `variablesSymbole` varchar(10),
  `variablesContenu` varchar(500),
  `variablesOrdre` int,
  PRIMARY KEY (`variablesId`)
) ENGINE=InnoDB;

CREATE TABLE `ville` (
  `villeId` int NOT NULL AUTO_INCREMENT,
  `gouverneratId` int NOT NULL,
  `villeNom` varchar(254),
  PRIMARY KEY (`villeId`),
  CONSTRAINT `fk_ville_0` FOREIGN KEY (`gouverneratId`) REFERENCES `gouvernerat` (`gouverneratId`)
) ENGINE=InnoDB;

CREATE TABLE `xte_transaction_paiement` (
  `transactionId` int NOT NULL AUTO_INCREMENT,
  `appelOffreId` int NOT NULL,
  `soumissionnaireReference` int NOT NULL,
  `transactionPaiementDate` datetime,
  `transactionPaiementMontant` varchar(250),
  PRIMARY KEY (`transactionId`),
  CONSTRAINT `fk_xte_transaction_paiement_0` FOREIGN KEY (`appelOffreId`) REFERENCES `appeloffres` (`appeloffresId`),
  CONSTRAINT `fk_xte_transaction_paiement_1` FOREIGN KEY (`soumissionnaireReference`) REFERENCES `soumissionnaire` (`soumissionnaireReference`)
) ENGINE=InnoDB;

CREATE TABLE `xtelog` (
  `logId` int NOT NULL,
  `evenementId` int,
  `logLibelle` varchar(20),
  `logDescription` text,
  `logActivation` tinyint(1),
  `logsuppression` tinyint(1),
  `logTemp` text,
  PRIMARY KEY (`logId`),
  CONSTRAINT `fk_xtelog_0` FOREIGN KEY (`evenementId`) REFERENCES `evenement` (`evenementId`)
) ENGINE=InnoDB;

CREATE TABLE `xtesoumissionnairedocumentjuridique` (
  `xteSoumissionnaireDocumentJuridiqueReference` int NOT NULL AUTO_INCREMENT,
  `xteSoumissionnaireDocumentJuridiqueSF` tinyint(1),
  `xteSoumissionnaireDocumentJuridiqueSSS` tinyint(1),
  `xteSoumissionnaireDocumentJuridiqueANF` tinyint(1),
  `soumissionnaireReference` int,
  PRIMARY KEY (`xteSoumissionnaireDocumentJuridiqueReference`),
  CONSTRAINT `fk_xtesoumissionnairedocumentjuridique_0` FOREIGN KEY (`soumissionnaireReference`) REFERENCES `soumissionnaire` (`soumissionnaireReference`)
) ENGINE=InnoDB;

SET FOREIGN_KEY_CHECKS = 1;
