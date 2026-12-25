package com.xtensus.passosyf.gmp.facturation.infrastructure;

import com.xtensus.passosyf.gmp.facturation.domain.Avance;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AvanceJdbc {

    private final JdbcClient jdbc;

    public List<Avance> lister(List<Integer> lots) {
        return lots.isEmpty() ? List.of() : jdbc.sql("""
                        SELECT a.avanceReference AS id, a.lotReference AS lotId, a.avanceIntitule AS intitule, a.avanceDescription AS description,
                               DATE(a.avanceDateDemande) AS dateDemande, DATE(a.avanceDateAccord) AS dateAccord, a.modeReglementId,
                               m.modeReglementLibelle AS modeReglement, a.etatId, e.etatLibelle AS etat,
                               CAST(a.avancePourcentageDemande AS DECIMAL(8, 3)) AS pourcentage,
                               COALESCE(g.montant_ht, CAST(a.avanceMontantHT AS DECIMAL(20, 3))) AS montantHt,
                               COALESCE(g.montant_ttc, CAST(a.avanceMontantTTC AS DECIMAL(20, 3))) AS montantTtc
                        FROM avance a JOIN modereglement m ON m.modeReglementId = a.modeReglementId JOIN etat e ON e.etatId = a.etatId
                        LEFT JOIN gmp_avance g ON g.avance_id = a.avanceReference
                        WHERE a.lotReference IN (:lots) ORDER BY a.avanceReference""").param("lots", lots).query(Avance.class).list();
    }

    public void creer(int appelOffresId, Avance a) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO avance (appelOffreReference, lotReference, modeReglementId, etatId, avanceIntitule, avanceDescription,
                               avanceDateDemande, avanceDateAccord, avancePourcentageDemande, avanceMontantHT, avanceMontantTTC)
                        VALUES (:ao, :lot, :mode, :etat, :intitule, :description, :demande, :accord, :pourcentage, :ht, :ttc)""")
                .param("ao", appelOffresId).param("lot", a.lotId()).param("mode", a.modeReglementId()).param("etat", a.etatId())
                .param("intitule", a.intitule()).param("description", a.description()).param("demande", a.dateDemande())
                .param("accord", a.dateAccord()).param("pourcentage", a.pourcentage()).param("ht", a.montantHt()).param("ttc", a.montantTtc())
                .update(cle, "avanceReference");
        montants(cle.getKey().intValue(), a);
    }

    public void modifier(Avance a) {
        jdbc.sql("""
                        UPDATE avance SET modeReglementId = :mode, etatId = :etat, avanceIntitule = :intitule, avanceDescription = :description,
                               avanceDateDemande = :demande, avanceDateAccord = :accord, avancePourcentageDemande = :pourcentage,
                               avanceMontantHT = :ht, avanceMontantTTC = :ttc
                        WHERE avanceReference = :id""")
                .param("id", a.id()).param("mode", a.modeReglementId()).param("etat", a.etatId()).param("intitule", a.intitule())
                .param("description", a.description()).param("demande", a.dateDemande()).param("accord", a.dateAccord())
                .param("pourcentage", a.pourcentage()).param("ht", a.montantHt()).param("ttc", a.montantTtc()).update();
        montants(a.id(), a);
    }

    public void supprimer(int id) {
        jdbc.sql("DELETE FROM gmp_avance WHERE avance_id = :id").param("id", id).update();
        jdbc.sql("DELETE FROM avance WHERE avanceReference = :id").param("id", id).update();
    }

    private void montants(int id, Avance a) {
        jdbc.sql("""
                        INSERT INTO gmp_avance (avance_id, montant_ht, montant_ttc) VALUES (:id, :ht, :ttc)
                        ON DUPLICATE KEY UPDATE montant_ht = :ht, montant_ttc = :ttc""")
                .param("id", id).param("ht", a.montantHt()).param("ttc", a.montantTtc()).update();
    }
}
