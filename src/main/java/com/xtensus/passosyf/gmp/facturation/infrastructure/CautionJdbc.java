package com.xtensus.passosyf.gmp.facturation.infrastructure;

import com.xtensus.passosyf.gmp.execution.CautionsDefinitives;
import com.xtensus.passosyf.gmp.facturation.domain.Caution;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CautionJdbc implements CautionsDefinitives {

    private final JdbcClient jdbc;

    public List<Caution> lister(int marcheId) {
        return jdbc.sql("""
                        SELECT c.cautionDefinitveRefrence AS id, UPPER(c.cautionDefinitveType) AS type, g.lot_id AS lotId,
                               c.cautionDefinitveNomBanque AS banque, COALESCE(g.montant, CAST(c.cautionDefinitveMontant AS DECIMAL(20, 3)), 0) AS montant,
                               CAST(c.cautionDefinitivePourcentageDemande AS DECIMAL(8, 2)) AS pourcentage,
                               DATE(c.cautionDefinitveDateProduction) AS dateProduction, DATE(c.cautionDefinitveDateReception) AS dateReception
                        FROM cautiondefinitive c LEFT JOIN gmp_caution g ON g.caution_id = c.cautionDefinitveRefrence
                        WHERE c.marcheReference = :id AND c.cautionDefinitveType IN ('Marche', 'Avance', 'Avenant')
                        ORDER BY c.cautionDefinitveRefrence""").param("id", marcheId).query(Caution.class).list();
    }

    public void creer(int marcheId, int etatId, Caution c, LocalDateTime date) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO cautiondefinitive (marcheReference, etatId, cautionDefinitveType, cautionDefinitveNomBanque, cautionDefinitveMontant,
                               cautionDefinitivePourcentageDemande, cautionDefinitveDateProduction, cautionDefinitveDateReception,
                               cautionDefinitveDateInsertionSysteme)
                        VALUES (:marche, :etat, :type, :banque, :montant, :pourcentage, :production, :reception, :date)""")
                .param("marche", marcheId).param("etat", etatId).param("type", c.type().libelle()).param("banque", c.banque())
                .param("montant", c.montant()).param("pourcentage", c.pourcentage()).param("production", c.dateProduction())
                .param("reception", c.dateReception()).param("date", date).update(cle, "cautionDefinitveRefrence");
        jdbc.sql("INSERT INTO gmp_caution (caution_id, lot_id, montant) VALUES (:id, :lot, :montant)")
                .param("id", cle.getKey().intValue()).param("lot", c.lotId()).param("montant", c.montant()).update();
    }

    public void modifier(Caution c) {
        jdbc.sql("""
                        UPDATE cautiondefinitive SET cautionDefinitveNomBanque = :banque, cautionDefinitveMontant = :montant,
                               cautionDefinitivePourcentageDemande = :pourcentage, cautionDefinitveDateProduction = :production,
                               cautionDefinitveDateReception = :reception
                        WHERE cautionDefinitveRefrence = :id""")
                .param("id", c.id()).param("banque", c.banque()).param("montant", c.montant()).param("pourcentage", c.pourcentage())
                .param("production", c.dateProduction()).param("reception", c.dateReception()).update();
        jdbc.sql("""
                        INSERT INTO gmp_caution (caution_id, lot_id, montant) VALUES (:id, :lot, :montant)
                        ON DUPLICATE KEY UPDATE montant = :montant""")
                .param("id", c.id()).param("lot", c.lotId()).param("montant", c.montant()).update();
    }

    public void supprimer(int id) {
        jdbc.sql("DELETE FROM gmp_caution WHERE caution_id = :id").param("id", id).update();
        jdbc.sql("DELETE FROM cautiondefinitive WHERE cautionDefinitveRefrence = :id").param("id", id).update();
    }

    @Override
    public BigDecimal total(int marcheId) {
        return lister(marcheId).stream().filter(c -> c.type() == Caution.Type.MARCHE).map(Caution::montant).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
