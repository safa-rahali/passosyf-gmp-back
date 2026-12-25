package com.xtensus.passosyf.gmp.fournisseurs.infrastructure;

import com.xtensus.passosyf.gmp.fournisseurs.domain.Exclusion;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Table héritée {@code soumissionnaireblacklist}. */
@Repository
@RequiredArgsConstructor
public class ExclusionJdbc {

    private final JdbcClient jdbc;

    public List<Exclusion> lister(int fournisseurId) {
        return jdbc.sql("""
                        SELECT soumissionnaireBlackListId AS id, blackListeMotiftId AS motifId,
                               soumissionnaireBlackListDateDebut AS debut, soumissionnaireBlackListDateFin AS fin,
                               soumissionnaireBlackListDecision AS decision
                        FROM soumissionnaireblacklist WHERE soumissionnaireId = :fournisseur
                        ORDER BY soumissionnaireBlackListId DESC""")
                .param("fournisseur", fournisseurId).query(Exclusion.class).list();
    }

    public void creer(int fournisseurId, Exclusion e) {
        jdbc.sql("""
                        INSERT INTO soumissionnaireblacklist (soumissionnaireId, blackListeMotiftId,
                               soumissionnaireBlackListDateDebut, soumissionnaireBlackListDateFin, soumissionnaireBlackListDecision)
                        VALUES (:fournisseur, :motif, :debut, :fin, :decision)""")
                .param("fournisseur", fournisseurId).param("motif", e.motifId()).param("debut", e.debut())
                .param("fin", e.fin()).param("decision", e.decision()).update();
    }

    public int modifier(int fournisseurId, Exclusion e) {
        return jdbc.sql("""
                        UPDATE soumissionnaireblacklist SET blackListeMotiftId = :motif, soumissionnaireBlackListDateDebut = :debut,
                               soumissionnaireBlackListDateFin = :fin, soumissionnaireBlackListDecision = :decision
                        WHERE soumissionnaireBlackListId = :id AND soumissionnaireId = :fournisseur""")
                .param("motif", e.motifId()).param("debut", e.debut()).param("fin", e.fin()).param("decision", e.decision())
                .param("id", e.id()).param("fournisseur", fournisseurId).update();
    }

    /** La décision scannée empêche la suppression : elle est rattachée à l'inscription. */
    public boolean aDesDocuments(int id) {
        return !jdbc.sql("SELECT 1 FROM document WHERE documentSoumissionnaireblacklist = :id LIMIT 1").param("id", id)
                .query(Integer.class).list().isEmpty();
    }

    public int supprimer(int fournisseurId, int id) {
        return jdbc.sql("DELETE FROM soumissionnaireblacklist WHERE soumissionnaireBlackListId = :id AND soumissionnaireId = :fournisseur")
                .param("id", id).param("fournisseur", fournisseurId).update();
    }
}
