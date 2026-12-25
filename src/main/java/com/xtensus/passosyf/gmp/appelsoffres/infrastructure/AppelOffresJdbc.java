package com.xtensus.passosyf.gmp.appelsoffres.infrastructure;

import com.xtensus.passosyf.gmp.appelsoffres.domain.AppelOffres;
import com.xtensus.passosyf.gmp.appelsoffres.domain.ParametreAppelOffres;
import com.xtensus.passosyf.gmp.appelsoffres.domain.SaisieAppelOffres;
import com.xtensus.passosyf.gmp.parametrage.Parametres.Modele;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Tables héritées {@code appeloffres}, {@code variablesappeloffres}, {@code appeloffresoumissionnaire} et {@code commissionappeloffre}. */
@Repository
@RequiredArgsConstructor
public class AppelOffresJdbc {

    /** État principal d'un AO qui n'est pas encore en dépouillement. */
    public static final int AVANT_DEPOUILLEMENT = 1;

    // Les montants hérités sont en FLOAT : la conversion en DECIMAL garde tous les chiffres stockés.
    private static final String SELECTION = """
            SELECT a.appeloffresId AS id, a.appelOffreCode AS code, a.appelOffreIntitule AS intitule, a.appelOffreObjet AS objet,
                   a.natureId, a.modeReglementId, CAST(a.appelOffrePrixDoc AS DECIMAL(20, 3)) AS prixDocument,
                   CAST(a.appelOffreCoutEstime AS DECIMAL(20, 3)) AS coutEstime, COALESCE(a.appelOffreNbrLots, 0) AS nombreLots,
                   a.appelOffreDatePublication AS datePublication, a.appelOffreDateLimiteRetrait AS dateLimiteRetrait,
                   a.appelOffreDateLimiteRemise AS dateLimiteRemise, a.appelOffreDateSeanceOuverturePlis AS dateOuverturePlis,
                   a.realisationId AS dossierPpmId, a.appelOffreAvis AS avis, a.detailsAnnulation AS annulation,
                   a.etatId, e.etatLibelle AS etat, COALESCE(a.appelOffreEtatPrincipale, 1) AS etapeDepouillement,
                   a.cahierChargesGeneralReference AS cahierId,
                   (SELECT MIN(c.commissionReference) FROM commissionappeloffre c WHERE c.appelOffreReference = a.appeloffresId) AS commissionId,
                   COALESCE(l.lots, 0) AS lotsSaisis, COALESCE(l.phases, 0) AS nombrePhases, COALESCE(l.saisies, 0) AS phasesSaisies,
                   COALESCE(l.completes, FALSE) AS phasesCompletes,
                   (SELECT COUNT(*) FROM appeloffresoumissionnaire s WHERE s.appelOffreReference = a.appeloffresId) AS nombreFournisseurs
            FROM appeloffres a JOIN etat e ON e.etatId = a.etatId
            LEFT JOIN (SELECT t.appelOffreReference, COUNT(*) AS lots, SUM(COALESCE(t.lotNombrePhases, 0)) AS phases, SUM(t.saisies) AS saisies,
                              MIN(t.saisies = COALESCE(t.lotNombrePhases, 0)) AS completes
                       FROM (SELECT lot.appelOffreReference, lot.lotNombrePhases,
                                    (SELECT COUNT(*) FROM phase p WHERE p.lotReference = lot.lotReference) AS saisies
                             FROM lot WHERE COALESCE(lot.lotType, '') <> 'Avenant') t
                       GROUP BY t.appelOffreReference) l ON l.appelOffreReference = a.appeloffresId\s""";

    private final JdbcClient jdbc;

    public List<AppelOffres> lister() {
        return jdbc.sql(SELECTION + "ORDER BY a.appeloffresId DESC").query(AppelOffres.class).list();
    }

    public Optional<AppelOffres> trouver(int id) {
        return jdbc.sql(SELECTION + "WHERE a.appeloffresId = :id").param("id", id).query(AppelOffres.class).optional();
    }

    public List<Integer> tous() {
        return jdbc.sql("SELECT appeloffresId FROM appeloffres").query(Integer.class).list();
    }

    /** AO dont le dossier PPM relève de l'une de ces autorités, ou suivis par l'une de ces commissions. */
    public List<Integer> duPerimetre(Collection<Integer> autorites, Collection<Integer> commissions) {
        return jdbc.sql("""
                        SELECT a.appeloffresId FROM appeloffres a JOIN gmp_dossier_ppm d ON d.id = a.realisationId
                        WHERE d.autorite_id IN (:autorites)
                        UNION
                        SELECT c.appelOffreReference FROM commissionappeloffre c WHERE c.commissionReference IN (:commissions)""")
                .param("autorites", nonVide(autorites)).param("commissions", nonVide(commissions)).query(Integer.class).list();
    }

    public boolean codeUtilise(String code, int saufId) {
        return existe("SELECT 1 FROM appeloffres WHERE appelOffreCode = :code AND appeloffresId <> :id", Map.of("code", code, "id", saufId));
    }

    public List<Integer> dossiersUtilises() {
        return jdbc.sql("SELECT DISTINCT realisationId FROM appeloffres WHERE realisationId IS NOT NULL").query(Integer.class).list();
    }

    public int creer(SaisieAppelOffres s, int dossierPpmId, int etatId, List<Modele> modele) {
        Map<String, Object> valeurs = colonnes(s);
        valeurs.put("realisationId", dossierPpmId);
        valeurs.put("etatId", etatId);
        valeurs.put("appelOffreEtatPrincipale", AVANT_DEPOUILLEMENT);
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO appeloffres (" + String.join(", ", valeurs.keySet()) + ") VALUES (:"
                + String.join(", :", valeurs.keySet()) + ")").params(valeurs).update(cle);
        int id = cle.getKey().intValue();
        for (Modele m : modele) {
            jdbc.sql("""
                            INSERT INTO variablesappeloffres (appelOffresId, variablesAppelOffresOrdre, variablesAppelOffresLibelle,
                                   variablesAppelOffresValeur, variablesAppelOffresSymbole, variablesAppelOffresContenu)
                            VALUES (:id, :ordre, :libelle, :valeur, :symbole, :contenu)""")
                    .param("id", id).param("ordre", m.ordre()).param("libelle", m.libelle()).param("valeur", m.valeur())
                    .param("symbole", m.symbole()).param("contenu", m.contenu()).update();
        }
        return id;
    }

    public void modifier(int id, SaisieAppelOffres s) {
        Map<String, Object> valeurs = colonnes(s);
        jdbc.sql("UPDATE appeloffres SET " + String.join(", ", valeurs.keySet().stream().map(c -> c + " = :" + c).toList())
                + " WHERE appeloffresId = :id").params(valeurs).param("id", id).update();
    }

    public void changerEtat(int id, int etatId) {
        jdbc.sql("UPDATE appeloffres SET etatId = :etat WHERE appeloffresId = :id").param("etat", etatId).param("id", id).update();
    }

    public void annuler(int id, int etatId, String details) {
        jdbc.sql("UPDATE appeloffres SET etatId = :etat, detailsAnnulation = :details WHERE appeloffresId = :id")
                .param("etat", etatId).param("details", details).param("id", id).update();
    }

    public void enregistrerAvis(int id, String avis) {
        jdbc.sql("UPDATE appeloffres SET appelOffreAvis = :avis WHERE appeloffresId = :id").param("avis", avis).param("id", id).update();
    }

    public void affecterCahier(int id, int cahierId) {
        jdbc.sql("""
                        UPDATE appeloffres SET cahierChargesGeneralReference = :cahier, cahierClausesAdministrativesReference =
                               (SELECT MIN(cahierClausesAdministrativesReference) FROM cahierclausesadministratives
                                WHERE cahierChargesGeneralReference = :cahier)
                        WHERE appeloffresId = :id""").param("cahier", cahierId).param("id", id).update();
    }

    public void affecterCommission(int id, int commissionId) {
        jdbc.sql("INSERT INTO commissionappeloffre (commissionReference, appelOffreReference) VALUES (:commission, :id)")
                .param("commission", commissionId).param("id", id).update();
    }

    public boolean aDesElementsLies(int id) {
        return existe("""
                SELECT 1 FROM appeloffres WHERE appeloffresId = :id AND (
                    EXISTS (SELECT 1 FROM lot WHERE appelOffreReference = :id)
                    OR EXISTS (SELECT 1 FROM commissionappeloffre WHERE appelOffreReference = :id)
                    OR EXISTS (SELECT 1 FROM appeloffresoumissionnaire WHERE appelOffreReference = :id)
                    OR EXISTS (SELECT 1 FROM document WHERE documentAppelOffreId = :id)
                    OR EXISTS (SELECT 1 FROM plainte WHERE plainteAoReference = :id)
                    OR EXISTS (SELECT 1 FROM appeloffreclarification WHERE appelOffreId = :id)
                    OR EXISTS (SELECT 1 FROM correspondanceclarification WHERE appelOffreId = :id)
                    OR EXISTS (SELECT 1 FROM xte_transaction_paiement WHERE appelOffreId = :id)
                    OR EXISTS (SELECT 1 FROM soumission WHERE appelOffreReference = :id))""", Map.of("id", id));
    }

    public void supprimer(int id) {
        jdbc.sql("DELETE FROM variablesappeloffres WHERE appelOffresId = :id").param("id", id).update();
        jdbc.sql("DELETE FROM appeloffres WHERE appeloffresId = :id").param("id", id).update();
    }

    public List<Integer> fournisseurs(int id) {
        return jdbc.sql("SELECT soumissionnaireReference FROM appeloffresoumissionnaire WHERE appelOffreReference = :id ORDER BY 1")
                .param("id", id).query(Integer.class).list();
    }

    public void remplacerFournisseurs(int id, Collection<Integer> fournisseurs) {
        jdbc.sql("DELETE FROM appeloffresoumissionnaire WHERE appelOffreReference = :id").param("id", id).update();
        for (Integer fournisseur : fournisseurs) {
            jdbc.sql("INSERT INTO appeloffresoumissionnaire (appelOffreReference, soumissionnaireReference) VALUES (:id, :fournisseur)")
                    .param("id", id).param("fournisseur", fournisseur).update();
        }
    }

    public List<ParametreAppelOffres> parametres(int id) {
        return jdbc.sql("""
                        SELECT variablesAppelOffresId AS id, variablesAppelOffresLibelle AS libelle,
                               CAST(variablesAppelOffresValeur AS CHAR) AS valeur, variablesAppelOffresSymbole AS symbole,
                               variablesAppelOffresContenu AS contenu, variablesAppelOffresOrdre AS ordre
                        FROM variablesappeloffres WHERE appelOffresId = :id
                        ORDER BY variablesAppelOffresOrdre IS NULL, variablesAppelOffresOrdre, variablesAppelOffresId""")
                .param("id", id).query(ParametreAppelOffres.class).list();
    }

    public void modifierParametre(int parametreId, BigDecimal valeur, String contenu) {
        jdbc.sql("""
                        UPDATE variablesappeloffres SET variablesAppelOffresValeur = :valeur, variablesAppelOffresContenu = :contenu
                        WHERE variablesAppelOffresId = :id""")
                .param("valeur", valeur).param("contenu", contenu).param("id", parametreId).update();
    }

    private boolean existe(String sql, Map<String, Object> parametres) {
        return !jdbc.sql(sql).params(parametres).query(Integer.class).list().isEmpty();
    }

    /** Une liste vide n'est pas admise par IN ; aucun identifiant ne vaut -1. */
    private static Collection<Integer> nonVide(Collection<Integer> ids) {
        return ids.isEmpty() ? List.of(-1) : ids;
    }

    private static Map<String, Object> colonnes(SaisieAppelOffres s) {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("appelOffreCode", s.code().strip());
        c.put("appelOffreIntitule", s.intitule().strip());
        c.put("appelOffreObjet", s.objet().strip());
        c.put("natureId", s.natureId());
        c.put("modeReglementId", s.modeReglementId());
        c.put("appelOffrePrixDoc", s.prixDocument());
        c.put("appelOffreNbrLots", s.nombreLots());
        c.put("appelOffreCoutEstime", s.coutEstime());
        c.put("appelOffreDatePublication", s.datePublication());
        c.put("appelOffreDateLimiteRetrait", s.dateLimiteRetrait());
        c.put("appelOffreDateLimiteRemise", s.dateLimiteRemise());
        c.put("appelOffreDateSeanceOuverturePlis", s.dateOuverturePlis());
        return c;
    }
}
