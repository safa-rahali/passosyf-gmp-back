package com.xtensus.passosyf.gmp.cloture.infrastructure;

import com.xtensus.passosyf.gmp.cloture.domain.PeriodeGarantie;
import com.xtensus.passosyf.gmp.cloture.domain.ProcesVerbal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Tables héritées {@code pv}, {@code pvmarche} et {@code periodegrantie}. */
@Repository
@RequiredArgsConstructor
public class ReceptionJdbc {

    private final JdbcClient jdbc;

    /** L'ancienne application notait la date de réception dans {@code pvDateInsertion}. */
    public List<ProcesVerbal> pvLots(List<Integer> lots) {
        return lots.isEmpty() ? List.of() : jdbc.sql("""
                        SELECT p.pvReference AS id, p.lotReference AS lotId, p.typePVId AS typeId, t.typePVNom AS type, p.pvLibelle AS libelle,
                               DATE(COALESCE(p.pvDateSignature, p.pvDateInsertion)) AS date, p.pvDescription AS description
                        FROM pv p JOIN typepv t ON t.typePVId = p.typePVId
                        WHERE p.lotReference IN (:lots) AND p.typePVId IN (3, 4) ORDER BY p.pvReference""")
                .param("lots", lots).query(ProcesVerbal.class).list();
    }

    public List<ProcesVerbal> pvMarche(int marcheId) {
        return jdbc.sql("""
                        SELECT p.pvReference AS id, NULL AS lotId, p.typePVId AS typeId, t.typePVNom AS type, p.pvLibelle AS libelle,
                               DATE(COALESCE(p.pvDateSignature, p.pvDateInsertion)) AS date, p.pvDescription AS description
                        FROM pvmarche p JOIN typepv t ON t.typePVId = p.typePVId WHERE p.marcheId = :id ORDER BY p.pvReference""")
                .param("id", marcheId).query(ProcesVerbal.class).list();
    }

    public void creerPvLot(int appelOffresId, int lotId, int typeId, String libelle, LocalDate date, LocalDateTime saisie, String description) {
        jdbc.sql("""
                        INSERT INTO pv (typePVId, appelOffreReference, lotReference, pvLibelle, pvDateSignature, pvDateInsertion, pvDescription)
                        VALUES (:type, :ao, :lot, :libelle, :date, :saisie, :description)""")
                .param("type", typeId).param("ao", appelOffresId).param("lot", lotId).param("libelle", libelle).param("date", date)
                .param("saisie", saisie).param("description", description).update();
    }

    public void creerPvMarche(int marcheId, int typeId, String libelle, LocalDate date, LocalDateTime saisie, String description) {
        jdbc.sql("""
                        INSERT INTO pvmarche (marcheId, typePVId, pvLibelle, pvDateSignature, pvDateInsertion, pvDescription)
                        VALUES (:marche, :type, :libelle, :date, :saisie, :description)""")
                .param("marche", marcheId).param("type", typeId).param("libelle", libelle).param("date", date).param("saisie", saisie)
                .param("description", description).update();
    }

    public List<PeriodeGarantie> periodes(List<Integer> lots) {
        return lots.isEmpty() ? List.of() : jdbc.sql("""
                        SELECT periodeGrantieId AS id, lotId, periodeGrantieDateDemarage AS debut, periodeGrantieDuree AS dureeJours
                        FROM periodegrantie WHERE lotId IN (:lots) ORDER BY periodeGrantieId""")
                .param("lots", lots).query(PeriodeGarantie.class).list();
    }

    public void ouvrirGarantie(int appelOffresId, int lotId, String code, LocalDate debut, Integer dureeJours) {
        jdbc.sql("""
                        INSERT INTO periodegrantie (lotId, appelOffreId, periodeGrantieLibelle, periodeGrantieObjet, periodeGrantieDateDemarage,
                               periodeGrantieDuree)
                        VALUES (:lot, :ao, :libelle, :libelle, :debut, :duree)""")
                .param("lot", lotId).param("ao", appelOffresId).param("libelle", "PG_" + code).param("debut", debut).param("duree", dureeJours)
                .update();
    }
}
