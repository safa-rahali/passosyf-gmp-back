package com.xtensus.passosyf.gmp.execution.infrastructure;

import com.xtensus.passosyf.gmp.execution.domain.Avenant;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AvenantJdbc {

    private final JdbcClient jdbc;

    public List<Avenant> lister(int marcheId) {
        return jdbc.sql("""
                        SELECT lot_id AS lotId, phase_id AS phaseId, numero, pourcentage, montant_ht AS montantHt, montant_ttc AS montantTtc
                        FROM gmp_avenant WHERE marche_id = :id""").param("id", marcheId).query(Avenant.class).list();
    }

    public void creer(int marcheId, Avenant a, int tvaId, LocalDateTime date, String utilisateur) {
        jdbc.sql("""
                        INSERT INTO gmp_avenant (lot_id, phase_id, marche_id, numero, pourcentage, tva_id, montant_ht, montant_ttc, cree_le, cree_par)
                        VALUES (:lot, :phase, :marche, :numero, :pourcentage, :tva, :ht, :ttc, :date, :par)""")
                .param("lot", a.lotId()).param("phase", a.phaseId()).param("marche", marcheId).param("numero", a.numero())
                .param("pourcentage", a.pourcentage()).param("tva", tvaId).param("ht", a.montantHt()).param("ttc", a.montantTtc())
                .param("date", date).param("par", utilisateur).update();
    }

    /** Sans effet sur un avenant hérité, qui n'a pas de ligne dans cette table. */
    public void modifier(int lotId, BigDecimal pourcentage, int tvaId, BigDecimal ht, BigDecimal ttc) {
        jdbc.sql("UPDATE gmp_avenant SET pourcentage = :pourcentage, tva_id = :tva, montant_ht = :ht, montant_ttc = :ttc WHERE lot_id = :lot")
                .param("lot", lotId).param("pourcentage", pourcentage).param("tva", tvaId).param("ht", ht).param("ttc", ttc).update();
    }

    public void supprimer(int lotId) {
        jdbc.sql("DELETE FROM gmp_avenant WHERE lot_id = :lot").param("lot", lotId).update();
    }
}
