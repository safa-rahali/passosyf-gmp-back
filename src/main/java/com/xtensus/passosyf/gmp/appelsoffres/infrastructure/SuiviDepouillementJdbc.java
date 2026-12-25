package com.xtensus.passosyf.gmp.appelsoffres.infrastructure;

import com.xtensus.passosyf.gmp.appelsoffres.EtapeDepouillement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Avancement du dépouillement dans les tables héritées {@code appeloffres}, {@code etat_avancement} et {@code lot}. */
@Repository
@RequiredArgsConstructor
public class SuiviDepouillementJdbc {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final JdbcClient jdbc;

    public record EtatLot(int lotId, boolean techniqueClos, boolean financierClos) {
    }

    public void verrouiller(int id) {
        jdbc.sql("SELECT appeloffresId FROM appeloffres WHERE appeloffresId = :id FOR UPDATE").param("id", id).query(Integer.class).optional();
    }

    /** @param etatSecondaire identifiant hérité, par exemple 3 pour une étape terminée */
    public void avancer(int id, EtapeDepouillement etape, int etatSecondaire, LocalDateTime date) {
        jdbc.sql("UPDATE appeloffres SET appelOffreEtatPrincipale = :etape WHERE appeloffresId = :id")
                .param("etape", etape.id()).param("id", id).update();
        jdbc.sql("""
                        INSERT INTO etat_avancement (appeloffreReference, etat_principale_id, etat_secondaire_id, etat_avancement_date_changement_etat)
                        VALUES (:id, :etape, :etat, :date)""")
                .param("id", id).param("etape", etape.id()).param("etat", etatSecondaire).param("date", DATE.format(date)).update();
    }

    /** Un lot garde le libellé, et non l'identifiant, de l'état de ses évaluations. */
    public List<EtatLot> etatsLots(int appelOffresId, int etatTermine) {
        return jdbc.sql("""
                        SELECT l.lotReference AS lotId, COALESCE(l.lotEtatTechnique = e.etat_secondaire_disgnation, FALSE) AS techniqueClos,
                               COALESCE(l.lotEtatFinancier = e.etat_secondaire_disgnation, FALSE) AS financierClos
                        FROM lot l LEFT JOIN etat_secondaire e ON e.etat_secondaire_id = :etat WHERE l.appelOffreReference = :id""")
                .param("etat", etatTermine).param("id", appelOffresId).query(EtatLot.class).list();
    }

    public void changerEtatLot(int lotId, EtapeDepouillement etape, int etatSecondaire) {
        String colonne = etape == EtapeDepouillement.TECHNIQUE ? "lotEtatTechnique" : "lotEtatFinancier";
        jdbc.sql("UPDATE lot SET " + colonne + " = (SELECT etat_secondaire_disgnation FROM etat_secondaire WHERE etat_secondaire_id = :etat) "
                + "WHERE lotReference = :id").param("etat", etatSecondaire).param("id", lotId).update();
    }
}
