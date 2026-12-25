package com.xtensus.passosyf.gmp.appelsoffres.infrastructure;

import com.xtensus.passosyf.gmp.appelsoffres.domain.Cahier;
import com.xtensus.passosyf.gmp.appelsoffres.domain.Cahier.CritereCahier;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/**
 * Cahiers des charges. Deux paires de tables héritées portent les clauses : administratives (CCAG et
 * CCAP), techniques et financières (CCTP et CPS).
 */
@Repository
@RequiredArgsConstructor
public class CahierJdbc {

    /** Types écrits en dur dans l'ancien code, avec l'objet donné à chaque clause. */
    private static final Map<Integer, String> OBJETS = Map.of(
            1, "Cahier des clauses des critères administratifs généraux",
            2, "Cahier des clauses administratives particulières",
            3, "Cahier des clauses techniques particulières",
            4, "Cahier des prescriptions spécifiques");

    private enum Clause {
        ADMINISTRATIVE("cahierclausesadministratives", "criterecahierclausesadministratives", "cahierClausesAdministratives"),
        TECHNIQUE("cahierclausesfinancieresettechniques", "criterecahierclausefintech", "cahierClausesFinancieresEtTechniques");

        private final String table;
        private final String tableCriteres;
        private final String prefixe;

        Clause(String table, String tableCriteres, String prefixe) {
            this.table = table;
            this.tableCriteres = tableCriteres;
            this.prefixe = prefixe;
        }

        static Clause duType(int typeId) {
            return typeId <= 2 ? ADMINISTRATIVE : TECHNIQUE;
        }
    }

    private final JdbcClient jdbc;

    private record Ligne(int id, String code, String libelle, int nombreAppelsOffres) {
    }

    private static final String SELECTION = """
            SELECT c.cahierChargesGeneralReference AS id, c.cahierChargesGeneralCode AS code, c.cahierChargesGeneralLibelle AS libelle,
                   (SELECT COUNT(*) FROM appeloffres a WHERE a.cahierChargesGeneralReference = c.cahierChargesGeneralReference) AS nombreAppelsOffres
            FROM cahierchargesgeneral c\s""";

    /** Sans les critères. */
    public List<Cahier> lister() {
        return jdbc.sql(SELECTION + "ORDER BY c.cahierChargesGeneralReference DESC").query(Ligne.class).list().stream()
                .map(l -> new Cahier(l.id(), l.code(), l.libelle(), l.nombreAppelsOffres(), List.of())).toList();
    }

    public Optional<Cahier> trouver(int id) {
        return jdbc.sql(SELECTION + "WHERE c.cahierChargesGeneralReference = :id").param("id", id).query(Ligne.class).optional()
                .map(l -> new Cahier(l.id(), l.code(), l.libelle(), l.nombreAppelsOffres(), criteres(id)));
    }

    public boolean codeUtilise(String code, int saufId) {
        return !jdbc.sql("SELECT 1 FROM cahierchargesgeneral WHERE cahierChargesGeneralCode = :code AND cahierChargesGeneralReference <> :id")
                .param("code", code).param("id", saufId).query(Integer.class).list().isEmpty();
    }

    public int creer(String code, String libelle) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO cahierchargesgeneral (cahierChargesGeneralCode, cahierChargesGeneralLibelle) VALUES (:code, :libelle)")
                .param("code", code).param("libelle", libelle).update(cle);
        return cle.getKey().intValue();
    }

    public void modifier(int id, String code, String libelle) {
        jdbc.sql("""
                        UPDATE cahierchargesgeneral SET cahierChargesGeneralCode = :code, cahierChargesGeneralLibelle = :libelle
                        WHERE cahierChargesGeneralReference = :id""")
                .param("code", code).param("libelle", libelle).param("id", id).update();
    }

    public void remplacerCriteres(int id, List<CritereCahier> criteres) {
        supprimerClauses(id);
        // L'ancienne application crée toujours les clauses CCAG et CCTP, même sans critère.
        for (int typeId = 1; typeId <= 4; typeId++) {
            int type = typeId;
            List<CritereCahier> duType = criteres.stream().filter(c -> c.typeId() == type).toList();
            if (!duType.isEmpty() || typeId == 1 || typeId == 3) {
                creerClause(id, typeId, duType);
            }
        }
    }

    public void supprimer(int id) {
        supprimerClauses(id);
        jdbc.sql("DELETE FROM cahierchargesgeneral WHERE cahierChargesGeneralReference = :id").param("id", id).update();
    }

    private void creerClause(int cahierId, int typeId, List<CritereCahier> criteres) {
        Clause clause = Clause.duType(typeId);
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO " + clause.table + " (cahierChargesGeneralReference, typeCahierDesChargesId, " + clause.prefixe
                        + "Objet) VALUES (:cahier, :type, :objet)")
                .param("cahier", cahierId).param("type", typeId).param("objet", OBJETS.get(typeId)).update(cle);
        for (CritereCahier c : criteres) {
            jdbc.sql("INSERT INTO " + clause.tableCriteres + " (critereId, " + clause.prefixe + """
                            Reference, Operateur_id, Critere_typeElimination, Critere_noteBareme, Critere_valeurLimite)
                            VALUES (:critere, :clause, :operateur, :eliminatoire, :note, :limite)""")
                    .param("critere", c.critereId()).param("clause", cle.getKey().intValue()).param("operateur", c.operateurId())
                    .param("eliminatoire", c.eliminatoire() ? 1 : 0).param("note", c.noteBareme()).param("limite", c.valeurLimite())
                    .update();
        }
    }

    private void supprimerClauses(int id) {
        for (Clause clause : Clause.values()) {
            String cle = clause.prefixe + "Reference";
            jdbc.sql("DELETE FROM " + clause.tableCriteres + " WHERE " + cle + " IN (SELECT " + cle + " FROM " + clause.table
                    + " WHERE cahierChargesGeneralReference = :id)").param("id", id).update();
            jdbc.sql("DELETE FROM " + clause.table + " WHERE cahierChargesGeneralReference = :id").param("id", id).update();
        }
    }

    private List<CritereCahier> criteres(int id) {
        return jdbc.sql(selectionCriteres(Clause.ADMINISTRATIVE) + " UNION ALL " + selectionCriteres(Clause.TECHNIQUE)
                + " ORDER BY typeId, libelle").param("id", id).query(CritereCahier.class).list();
    }

    private static String selectionCriteres(Clause clause) {
        String cle = clause.prefixe + "Reference";
        return """
                SELECT x.critereId, k.typeCahierDesChargesId AS typeId, c.critereLibelle AS libelle, c.typeCritereId,
                       COALESCE(x.Critere_typeElimination, 0) = 1 AS eliminatoire, x.Critere_noteBareme AS noteBareme,
                       x.Operateur_id AS operateurId, x.Critere_valeurLimite AS valeurLimite
                FROM %s x JOIN %s k ON k.%s = x.%s JOIN critere c ON c.critereId = x.critereId
                WHERE k.cahierChargesGeneralReference = :id""".formatted(clause.tableCriteres, clause.table, cle, cle);
    }
}
