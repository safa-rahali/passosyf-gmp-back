package com.xtensus.passosyf.gmp.fournisseurs.infrastructure;

import com.xtensus.passosyf.gmp.fournisseurs.domain.IdentiteFournisseur;
import com.xtensus.passosyf.gmp.fournisseurs.domain.ResumeFournisseur;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Tables héritées {@code soumissionnaire} et {@code soumissionnairetypemarche}. */
@Repository
@RequiredArgsConstructor
public class FournisseurJdbc {

    /** États du compte, écrits en dur dans l'ancienne application. */
    public static final int COMPTE_INACTIF = 69;
    public static final int COMPTE_ACTIF = 71;
    /** État donné à tout nouveau fournisseur par l'ancienne application. */
    private static final int ETAT_INITIAL = 87;

    private static final String EXCLU = """
            EXISTS (SELECT 1 FROM soumissionnaireblacklist b WHERE b.soumissionnaireId = s.soumissionnaireReference
                    AND (b.soumissionnaireBlackListDateDebut IS NULL OR b.soumissionnaireBlackListDateDebut <= :jour)
                    AND (b.soumissionnaireBlackListDateFin IS NULL OR b.soumissionnaireBlackListDateFin >= :jour))""";

    private final JdbcClient jdbc;

    public List<ResumeFournisseur> lister(LocalDate jour) {
        return jdbc.sql("""
                        SELECT s.soumissionnaireReference AS id, s.soumissionnaireRaisonSociale AS raisonSociale,
                               s.soumissionnaireMatriculeFiscale AS matriculeFiscal, v.villeNom AS ville,
                               s.soumissionnaireTelEntreprise AS telephone, s.soumissionnaireMailEntreprise AS email,
                               COALESCE(s.soumissionnaireEtatCompte = :actif, FALSE) AS compteActif,
                               """ + EXCLU + """
                                AS exclu
                        FROM soumissionnaire s LEFT JOIN ville v ON v.villeId = s.soumissionnaireVille
                        ORDER BY s.soumissionnaireReference DESC""")
                .param("actif", COMPTE_ACTIF).param("jour", jour).query(ResumeFournisseur.class).list();
    }

    public boolean existe(int id) {
        return !jdbc.sql("SELECT 1 FROM soumissionnaire WHERE soumissionnaireReference = :id").param("id", id)
                .query(Integer.class).list().isEmpty();
    }

    public boolean exclu(int id, LocalDate jour) {
        return !jdbc.sql("SELECT 1 FROM soumissionnaire s WHERE s.soumissionnaireReference = :id AND " + EXCLU)
                .param("id", id).param("jour", jour).query(Integer.class).list().isEmpty();
    }

    public List<Integer> parTypeMarche(int typeMarcheId) {
        return jdbc.sql("SELECT DISTINCT soumissionnaireId FROM soumissionnairetypemarche WHERE typeMarcheId = :type")
                .param("type", typeMarcheId).query(Integer.class).list();
    }

    public Optional<IdentiteFournisseur> trouver(int id) {
        List<Integer> types = jdbc.sql("SELECT typeMarcheId FROM soumissionnairetypemarche WHERE soumissionnaireId = :id ORDER BY typeMarcheId")
                .param("id", id).query(Integer.class).list();
        return jdbc.sql("""
                        SELECT s.*, CAST(soumissionnaireCapital AS DECIMAL(20, 0)) AS capital
                        FROM soumissionnaire s WHERE soumissionnaireReference = :id""").param("id", id)
                .query((rs, n) -> new IdentiteFournisseur(
                        rs.getString("soumissionnaireRaisonSociale"), rs.getString("soumissionnaireMatriculeFiscale"),
                        rs.getString("soumissionnaireNumeroRegistreCommerce"), rs.getObject("formeJuridiqueId", Integer.class),
                        rs.getBigDecimal("capital"), rs.getObject("soumissionnaireAnneeCreation", LocalDate.class),
                        rs.getString("soumissionnaireNumeroRIB"), rs.getString("soumissionnaireAffiliationCNSS"), types,
                        rs.getString("soumissionnaireTelEntreprise"), rs.getString("soumissionnaireFax"),
                        rs.getString("soumissionnaireMailEntreprise"), rs.getString("soumissionnaireSiteWeb"),
                        rs.getString("soumissionnaireAdresseSiegeSocial"), rs.getObject("soumissionnaireCodePostalId", Integer.class),
                        rs.getObject("soumissionnairePays", Integer.class), rs.getObject("soumissionnaireGouvernorat", Integer.class),
                        rs.getObject("soumissionnaireVille", Integer.class), rs.getString("soumissionnaireNom"),
                        rs.getString("soumissionnairePrenom"), rs.getString("soumissionnaireIdentifiant"),
                        rs.getString("soumissionnaireTitre"), rs.getString("soumissionnaireMailRep"),
                        rs.getString("soumissionnaireTel"))).optional();
    }

    /** L'ancienne application crée le fournisseur avec un compte inactif. */
    public int creer(IdentiteFournisseur f) {
        Map<String, Object> valeurs = colonnes(f);
        valeurs.put("etatId", ETAT_INITIAL);
        valeurs.put("soumissionnaireEtatCompte", COMPTE_INACTIF);
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO soumissionnaire (" + String.join(", ", valeurs.keySet()) + ") VALUES (:"
                + String.join(", :", valeurs.keySet()) + ")").params(valeurs).update(cle);
        int id = cle.getKey().intValue();
        affecterTypes(id, f.typesMarche());
        return id;
    }

    public void modifier(int id, IdentiteFournisseur f) {
        Map<String, Object> valeurs = colonnes(f);
        String affectations = String.join(", ", valeurs.keySet().stream().map(c -> c + " = :" + c).toList());
        jdbc.sql("UPDATE soumissionnaire SET " + affectations + " WHERE soumissionnaireReference = :id")
                .params(valeurs).param("id", id).update();
        jdbc.sql("DELETE FROM soumissionnairetypemarche WHERE soumissionnaireId = :id").param("id", id).update();
        affecterTypes(id, f.typesMarche());
    }

    public void changerCompte(int id, boolean actif) {
        jdbc.sql("UPDATE soumissionnaire SET soumissionnaireEtatCompte = :etat WHERE soumissionnaireReference = :id")
                .param("etat", actif ? COMPTE_ACTIF : COMPTE_INACTIF).param("id", id).update();
    }

    public boolean compteActif(int id) {
        return !jdbc.sql("SELECT 1 FROM soumissionnaire WHERE soumissionnaireReference = :id AND soumissionnaireEtatCompte = :actif")
                .param("id", id).param("actif", COMPTE_ACTIF).query(Integer.class).list().isEmpty();
    }

    /** Vrai si un autre enregistrement désigne le fournisseur (soumission, plainte, document, liste rouge, paiement). */
    public boolean utilise(int id) {
        return jdbc.sql("""
                        SELECT EXISTS (SELECT 1 FROM soumission WHERE soumissionnaireReference = :id)
                            OR EXISTS (SELECT 1 FROM appeloffresoumissionnaire WHERE soumissionnaireReference = :id)
                            OR EXISTS (SELECT 1 FROM plainte WHERE plainteSoumissionaireReference = :id)
                            OR EXISTS (SELECT 1 FROM document WHERE documentSoumissionnaire = :id)
                            OR EXISTS (SELECT 1 FROM soumissionnaireblacklist WHERE soumissionnaireId = :id)
                            OR EXISTS (SELECT 1 FROM xte_transaction_paiement WHERE soumissionnaireReference = :id)
                            OR EXISTS (SELECT 1 FROM xtesoumissionnairedocumentjuridique WHERE soumissionnaireReference = :id)""")
                .param("id", id).query(Boolean.class).single();
    }

    public void supprimer(int id) {
        jdbc.sql("DELETE FROM soumissionnairetypemarche WHERE soumissionnaireId = :id").param("id", id).update();
        jdbc.sql("DELETE FROM soumissionnaire WHERE soumissionnaireReference = :id").param("id", id).update();
    }

    /** La ville appartient au gouvernorat, et le gouvernorat au pays. */
    public boolean adresseCoherente(int paysId, int gouvernoratId, int villeId) {
        return !jdbc.sql("""
                        SELECT 1 FROM ville v JOIN gouvernerat g ON g.gouverneratId = v.gouverneratId
                        WHERE v.villeId = :ville AND g.gouverneratId = :gouvernorat AND g.paysId = :pays""")
                .param("ville", villeId).param("gouvernorat", gouvernoratId).param("pays", paysId)
                .query(Integer.class).list().isEmpty();
    }

    private void affecterTypes(int id, List<Integer> types) {
        for (Integer type : types.stream().distinct().toList()) {
            jdbc.sql("INSERT INTO soumissionnairetypemarche (soumissionnaireId, typeMarcheId) VALUES (:id, :type)")
                    .param("id", id).param("type", type).update();
        }
    }

    private static Map<String, Object> colonnes(IdentiteFournisseur f) {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("soumissionnaireRaisonSociale", f.raisonSociale().strip());
        c.put("soumissionnaireMatriculeFiscale", f.matriculeFiscal().strip());
        c.put("soumissionnaireNumeroRegistreCommerce", f.registreCommerce().strip());
        c.put("formeJuridiqueId", f.formeJuridiqueId());
        c.put("soumissionnaireCapital", f.capital());
        c.put("soumissionnaireAnneeCreation", f.dateCreation());
        c.put("soumissionnaireNumeroRIB", f.rib().strip());
        c.put("soumissionnaireAffiliationCNSS", f.affiliationCnss().strip());
        c.put("soumissionnaireTelEntreprise", f.telephone().strip());
        c.put("soumissionnaireFax", f.fax().strip());
        c.put("soumissionnaireMailEntreprise", f.email().strip());
        c.put("soumissionnaireSiteWeb", f.siteWeb().strip());
        c.put("soumissionnaireAdresseSiegeSocial", f.adresse().strip());
        c.put("soumissionnaireCodePostalId", f.codePostal());
        c.put("soumissionnairePays", f.paysId());
        c.put("soumissionnaireGouvernorat", f.gouvernoratId());
        c.put("soumissionnaireVille", f.villeId());
        c.put("soumissionnaireNom", f.responsableNom().strip());
        c.put("soumissionnairePrenom", f.responsablePrenom().strip());
        c.put("soumissionnaireIdentifiant", f.responsableIdentifiant());
        c.put("soumissionnaireTitre", f.responsableTitre());
        c.put("soumissionnaireMailRep", f.responsableEmail().strip());
        c.put("soumissionnaireTel", f.responsableTelephone().strip());
        return c;
    }
}
