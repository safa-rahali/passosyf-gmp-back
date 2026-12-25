package com.xtensus.passosyf.gmp.appelsoffres.infrastructure;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviContrats.LotDepouille;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviContrats.MontantPhase;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Colonnes de {@code lot} et {@code phase} remplies à la conclusion d'un contrat. */
@Repository
@RequiredArgsConstructor
public class SuiviContratsJdbc {

    private final JdbcClient jdbc;

    public List<LotDepouille> lots(int appelOffresId) {
        return jdbc.sql("""
                        SELECT lotReference AS id, lotCode AS code, lotLibelle AS libelle, marcheReference AS marcheId,
                               contratDureeGarantie AS garantieJours
                        FROM lot WHERE appelOffreReference = :id AND COALESCE(lotType, '') <> 'Avenant'
                        ORDER BY lotNumOrdre, lotReference""")
                .param("id", appelOffresId).query(LotDepouille.class).list();
    }

    public void rattacher(int lotId, int marcheId, int garantieJours, List<MontantPhase> montants) {
        BigDecimal ht = BigDecimal.ZERO;
        BigDecimal ttc = BigDecimal.ZERO;
        for (MontantPhase m : montants) {
            jdbc.sql("""
                            UPDATE phase SET phaseMontantHTMarcheAttribue = :ht, phaseMontantTTCMarcheAttribue = :ttc, tauxTVAId = :tva
                            WHERE phaseReference = :id""")
                    .param("ht", m.montantHt()).param("ttc", m.montantTtc()).param("tva", m.tvaId()).param("id", m.phaseId()).update();
            ht = ht.add(m.montantHt());
            ttc = ttc.add(m.montantTtc());
        }
        jdbc.sql("""
                        UPDATE lot SET marcheReference = :marche, contratDureeGarantie = :garantie, lotMontantHTMarcheAttribue = :ht,
                               lotMontantTTCMarcheAttribue = :ttc WHERE lotReference = :id""")
                .param("marche", marcheId).param("garantie", garantieJours).param("ht", ht).param("ttc", ttc).param("id", lotId).update();
    }

    public void changerGarantie(int lotId, int garantieJours) {
        jdbc.sql("UPDATE lot SET contratDureeGarantie = :garantie WHERE lotReference = :id")
                .param("garantie", garantieJours).param("id", lotId).update();
    }

    public void detacher(int marcheId) {
        jdbc.sql("""
                        UPDATE phase p JOIN lot l ON l.lotReference = p.lotReference
                        SET p.phaseMontantHTMarcheAttribue = 0, p.phaseMontantTTCMarcheAttribue = 0 WHERE l.marcheReference = :id""")
                .param("id", marcheId).update();
        jdbc.sql("""
                        UPDATE lot SET marcheReference = NULL, contratDureeGarantie = NULL, lotMontantHTMarcheAttribue = 0,
                               lotMontantTTCMarcheAttribue = 0 WHERE marcheReference = :id""").param("id", marcheId).update();
    }
}
