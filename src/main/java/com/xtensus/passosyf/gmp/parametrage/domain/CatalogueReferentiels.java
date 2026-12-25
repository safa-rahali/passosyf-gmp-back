package com.xtensus.passosyf.gmp.parametrage.domain;

import com.xtensus.passosyf.gmp.parametrage.domain.Referentiel.Champ;
import com.xtensus.passosyf.gmp.parametrage.domain.Referentiel.TypeChamp;
import com.xtensus.passosyf.gmp.parametrage.domain.Referentiel.Usage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Référentiels simples de l'ancienne application (un écran et un bean chacun). Champs obligatoires :
 * ceux des anciens écrans. Longueurs : celles du mapping Hibernate, à vérifier sur la base réelle.
 * Les identifiants protégés sont ceux que l'ancienne application compare en dur.
 */
public final class CatalogueReferentiels {

    private static final Map<String, Referentiel> PAR_CODE = Stream.of(
            // Marchés
            de("types-marche", "Type de marché", "typemarche", "typeMarcheId").tri("typeMarcheOrdre, typeMarcheId")
                    .libelle("typeMarcheLibelle", 254).texte("acronyme", "typeMarcheAcronyme", "Acronyme", false, 20)
                    .texte("description", "typeMarcheDescription", "Description", false, 254)
                    .entier("ordre", "typeMarcheOrdre", "Ordre").reference("etatId", "etatId", "État", false, "etats")
                    .utilise("soumissionnaire", "typeMarche").utilise("soumissionnairetypemarche", "typeMarcheId").fin(),
            de("natures", "Nature", "nature", "natureId")
                    .libelle("natureLibelle", 254).texte("categorie", "natureCategorie", "Catégorie", true, 254)
                    .texte("description", "natureDescription", "Description", true, 254)
                    .utilise("appeloffres", "natureId").utilise("marche", "natureId").fin(),
            de("modes-reglement", "Mode de règlement", "modereglement", "modeReglementId")
                    .libelle("modeReglementLibelle", 254)
                    .utilise("appeloffres", "modeReglementId").utilise("avance", "modeReglementId").fin(),
            de("motifs", "Motif", "motif", "motifId")
                    .libelle("motifLibelle", 254).texte("categorie", "motifCategorie", "Catégorie", true, 254)
                    .texte("description", "motifDescription", "Description", true, 254)
                    .utilise("marche", "motifId").utilise("soumission", "motifId").fin(),
            de("taux-tva", "Taux de TVA", "tauxtva", "tauxTVAId").tri("tauxTVAValeur, tauxTVAId")
                    .pourcentage("valeur", "tauxTVAValeur", "Taux (%)")
                    .utilise("detailsoffrefinancier", "tvaId").utilise("lot", "tauxTVAId").utilise("phase", "tauxTVAId").fin(),
            de("devises", "Devise", "devise", "deviseId")
                    .libelle("deviseNom", 254).texte("identifiant", "deviseIdentifiant", "Identifiant", true, 254)
                    .entier("decimales", "deviseNbDecimale", "Nombre de décimales", true, 3)
                    .texte("nomDecimale", "deviseNomDecimale", "Nom de la décimale", true, 254)
                    .utilise("pays", "deviseId").fin(),
            // Cahiers des charges et critères
            de("categories-projet", "Catégorie de projet", "categorieprojet", "categorieProjetId")
                    .libelle("categorieProjetLibelle", 254)
                    .texte("description", "categorieProjetEnsembleCritere", "Ensemble de critères", true, 254)
                    .utilise("criterecategoriecritere", "categorieProjetId").fin(),
            de("criteres", "Critère", "critere", "critereId")
                    .libelle("critereLibelle", 254).texte("raccourci", "critereRaccourci", "Raccourci", true, 254)
                    .reference("typeId", "typeCritereId", "Type", true, "types-critere")
                    .reference("natureId", "natureCritereId", "Nature", true, "natures-critere")
                    .reference("operateurId", "operateurId", "Opérateur", false, "operateurs")
                    .booleen("eliminatoire", "critereTypeElimination", "Éliminatoire")
                    .entier("noteBareme", "critereNoteBareme", "Note du barème")
                    .entier("valeurLimite", "critereValeurLimite", "Valeur limite", false, Integer.MAX_VALUE)
                    .utilise("criterecahierclausefintech", "critereId")
                    .utilise("criterecahierclausesadministratives", "critereId")
                    .utilise("criterecategoriecritere", "critereId").fin(),
            // 1 administratif ; 2 et 3 cahier financier et technique.
            de("types-critere", "Type de critère", "typecritere", "typeCritereId").proteger(1, 2, 3)
                    .libelle("typeCritereNom", 254)
                    .texte("description", "typeCritereDescription", "Description", true, 254)
                    .utilise("critere", "typeCritereId").fin(),
            // 1 : critère quantitatif.
            de("natures-critere", "Nature de critère", "naturecritere", "natureCritereId").proteger(1)
                    .libelle("natureCritereLibelle", 254).utilise("critere", "natureCritereId").fin(),
            de("operateurs", "Opérateur", "operateur", "operateurId")
                    .libelle("operateurNom", 254).utilise("critere", "operateurId")
                    .utilise("criterecategoriecritere", "Operateur_id")
                    .utilise("criterecahierclausefintech", "Operateur_id")
                    .utilise("criterecahierclausesadministratives", "Operateur_id").fin(),
            de("types-cahier-charges", "Type de cahier des charges", "typecahierdescharges", "typeCahierDesChargesId")
                    .proteger(1, 2, 3, 4)
                    .libelle("typeCahierDesChargesDescription", 254)
                    .texte("code", "typeCahierDesChargesCode", "Code", true, 254)
                    .utilise("cahierclausesadministratives", "typeCahierDesChargesId")
                    .utilise("cahierclausesfinancieresettechniques", "typeCahierDesChargesId").fin(),
            // Fournisseurs
            de("formes-juridiques", "Forme juridique", "formejuridique", "formeJuridiqueId")
                    .libelle("formeJuridiqueNom", 254).utilise("soumissionnaire", "formeJuridiqueId").fin(),
            de("fonctions", "Fonction", "fonction", "fonctionId")
                    .libelle("fonctionLibelle", 254).utilise("soumissionnaire", "fonctionId").fin(),
            de("motifs-liste-rouge", "Motif de liste rouge", "blacklistemotif", "blackListeMotiftId")
                    .libelle("blackListeMotifLibelle", 100)
                    .texte("description", "blackListeMotifDescription", "Description", true, 1000)
                    .utilise("soumissionnaireblacklist", "blackListeMotiftId").fin(),
            // Deux tables de secteurs dans l'ancienne base : celle-ci est la seule liée aux lots.
            de("secteurs-activite", "Secteur d'activité", "secteuractivitee", "secteurActiviteeId")
                    .libelle("secteurActiviteeLibelle", 254).utilise("lot", "secteurActiviteeId").fin(),
            de("pays", "Pays", "pays", "paysId").tri("paysLibelle, paysId")
                    .libelle("paysLibelle", 254).texte("code", "paysCode", "Code", true, 254)
                    .reference("deviseId", "deviseId", "Devise", true, "devises")
                    .utilise("gouvernerat", "paysId").utilise("soumissionnaire", "soumissionnairePays").fin(),
            de("gouvernorats", "Gouvernorat", "gouvernerat", "gouverneratId").tri("gouverneratLibelle, gouverneratId")
                    .libelle("gouverneratLibelle", 254).reference("paysId", "paysId", "Pays", true, "pays")
                    .utilise("ville", "gouverneratId").utilise("soumissionnaire", "soumissionnaireGouvernorat").fin(),
            de("villes", "Ville", "ville", "villeId").tri("villeNom, villeId")
                    .libelle("villeNom", 254)
                    .reference("gouvernoratId", "gouverneratId", "Gouvernorat", true, "gouvernorats")
                    .utilise("soumissionnaire", "soumissionnaireVille").fin(),
            // Exécution. Procès-verbaux 2 à 4 et 6 à 8, factures 1 et 2 : choisis par le code.
            de("types-pv", "Type de procès-verbal", "typepv", "typePVId").proteger(2, 3, 4, 6, 7, 8)
                    .libelle("typePVNom", 254).texte("categorie", "typePVCategorie", "Catégorie", true, 254)
                    .texte("description", "typePVDescription", "Description", true, 254)
                    .utilise("pv", "typePVId").utilise("pvmarche", "typePVId").fin(),
            de("types-fiche-suivi", "Type de fiche de suivi", "typefichesuivitechnique", "typeFicheSuiviTechniqueId")
                    .libelle("typeFicheSuiviTechniqueLibelle", 254)
                    .utilise("fichesuivitechnique", "typeFicheSuiviTechniqueId").fin(),
            de("types-lettre", "Type de lettre", "typelettre", "typeLettreId")
                    .libelle("typeLettreLibelle", 254).utilise("lettre", "typeLettreId").fin(),
            de("types-facture", "Type de fiche de facture", "typeficheverificationfacture", "typeFicheVerificationFactureId")
                    .proteger(1, 2).libelle("typeFicheVerificationFactureLibelle", 254).lectureSeule().fin(),
            de("types-intervention", "Type d'intervention", "typeintervention", "typeInterventionId")
                    .libelle("typeInterventionLibelle", 45).utilise("intervention", "typeInterventionId").fin(),
            de("priorites", "Priorité", "priorite", "prioriteId").tri("prioriteOrdre, prioriteId")
                    .libelle("prioritelibelle", 45).entier("ordre", "prioriteOrdre", "Ordre")
                    .utilise("intervention", "prioriteId").fin(),
            de("statuts-intervention", "Statut d'intervention", "status", "statusId")
                    .libelle("statusLibelle", 45).utilise("intervention", "statusid").fin(),
            // Échanges
            de("categories-plainte", "Catégorie de plainte", "categorieplainte", "categoriePlainteId")
                    .libelle("categoriePlainteLibelle", 254).utilise("plainte", "categoriePlainteId").fin(),
            // Référentiels techniques : les règles comparent leurs identifiants.
            de("etats", "État", "etat", "etatId").tri("etatcategorieId, etatOrdre, etatId")
                    .libelle("etatLibelle", 254).entier("ordre", "etatOrdre", "Ordre")
                    .reference("categorieId", "etatcategorieId", "Catégorie", false, "categories-etat").lectureSeule().fin(),
            de("categories-etat", "Catégorie d'état", "etatcategorie", "etatcategorieId")
                    .libelle("etatcategorieLibelle", 45).lectureSeule().fin()
    ).collect(Collectors.toUnmodifiableMap(Referentiel::code, Function.identity()));

    private CatalogueReferentiels() {
    }

    public static Optional<Referentiel> trouver(String code) {
        return Optional.ofNullable(PAR_CODE.get(code));
    }

    public static Set<String> codes() {
        return PAR_CODE.keySet();
    }

    private static Constructeur de(String code, String objet, String table, String colonneId) {
        return new Constructeur(code, objet, table, colonneId);
    }

    private static final class Constructeur {

        private static final int ORDRE_MAX = 999;

        private final String code;
        private final String objet;
        private final String table;
        private final String id;
        private final List<Champ> champs = new ArrayList<>();
        private final List<Usage> usages = new ArrayList<>();
        private String tri;
        private Set<Integer> proteges = Set.of();
        private boolean lectureSeule;

        Constructeur(String code, String objet, String table, String id) {
            this.code = code;
            this.objet = objet;
            this.table = table;
            this.id = id;
            this.tri = id;
        }

        Constructeur tri(String colonnes) {
            tri = colonnes;
            return this;
        }

        Constructeur proteger(Integer... ids) {
            proteges = Set.of(ids);
            return this;
        }

        Constructeur lectureSeule() {
            lectureSeule = true;
            return this;
        }

        Constructeur utilise(String tableLiee, String colonne) {
            usages.add(new Usage(tableLiee, colonne));
            return this;
        }

        Constructeur libelle(String colonne, int max) {
            return texte("libelle", colonne, "Libellé", true, max);
        }

        Constructeur texte(String nom, String colonne, String intitule, boolean obligatoire, int max) {
            return champ(nom, colonne, TypeChamp.TEXTE, intitule, obligatoire, max, null);
        }

        Constructeur entier(String nom, String colonne, String intitule) {
            return entier(nom, colonne, intitule, false, ORDRE_MAX);
        }

        Constructeur entier(String nom, String colonne, String intitule, boolean obligatoire, int max) {
            return champ(nom, colonne, TypeChamp.ENTIER, intitule, obligatoire, max, null);
        }

        Constructeur pourcentage(String nom, String colonne, String intitule) {
            return champ(nom, colonne, TypeChamp.DECIMAL, intitule, true, 100, null);
        }

        Constructeur booleen(String nom, String colonne, String intitule) {
            return champ(nom, colonne, TypeChamp.BOOLEEN, intitule, false, 0, null);
        }

        Constructeur reference(String nom, String colonne, String intitule, boolean obligatoire, String parent) {
            return champ(nom, colonne, TypeChamp.REFERENCE, intitule, obligatoire, 0, parent);
        }

        private Constructeur champ(String nom, String colonne, TypeChamp type, String intitule, boolean obligatoire,
                                   int max, String parent) {
            champs.add(new Champ(nom, colonne, type, intitule, obligatoire, max, parent));
            return this;
        }

        Referentiel fin() {
            return new Referentiel(code, objet, table, id, tri, List.copyOf(champs), List.copyOf(usages), proteges, lectureSeule);
        }
    }
}
