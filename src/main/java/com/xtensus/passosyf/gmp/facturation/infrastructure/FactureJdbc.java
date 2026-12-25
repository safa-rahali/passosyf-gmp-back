package com.xtensus.passosyf.gmp.facturation.infrastructure;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.PhaseMarche;
import com.xtensus.passosyf.gmp.facturation.domain.Facture;
import com.xtensus.passosyf.gmp.facturation.domain.Facture.Ligne;
import com.xtensus.passosyf.gmp.facturation.domain.Facture.Type;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Tables héritées {@code ficheverificationfacture} et {@code ligneficheverificationfacture}. */
@Repository
@RequiredArgsConstructor
public class FactureJdbc {

    private final JdbcClient jdbc;

    private record Entete(int id, int typeId, int lotId, String numero, String intitule, String objet, LocalDate dateEdition, int etatId, String etat,
                          int etatOrdre) {
    }

    public List<Facture> lister(List<Integer> lots) {
        if (lots.isEmpty()) {
            return List.of();
        }
        Map<Integer, List<Ligne>> lignes = jdbc.sql("""
                        SELECT l.ligneFicheVerificationFactureReference AS id, l.ficheVerificationFactureReference AS factureId, l.phaseReference AS phaseId,
                               CAST(l.ligneficheverificationfacturePhasePourcentagePaiement AS DECIMAL(8, 2)) AS pourcentage,
                               COALESCE(g.montant_ht, CAST(l.ligneFicheVerificationFacturePhaseMontantHT
                                   * l.ligneficheverificationfacturePhasePourcentagePaiement / 100 AS DECIMAL(20, 3))) AS montantHt,
                               COALESCE(g.montant_ttc, CAST(l.ligneFicheVerificationFactureMontant AS DECIMAL(20, 3))) AS montantTtc,
                               COALESCE(g.acomptes_ttc, 0) AS acomptesTtc
                        FROM ligneficheverificationfacture l
                        LEFT JOIN gmp_facture_ligne g ON g.ligne_id = l.ligneFicheVerificationFactureReference
                        WHERE l.lotReference IN (:lots) ORDER BY l.ligneFicheVerificationFactureReference""")
                .param("lots", lots).query(Ligne.class).list().stream().collect(Collectors.groupingBy(Ligne::factureId));
        return jdbc.sql("""
                        SELECT f.ficheVerificationFactureReference AS id, f.typeFicheVerificationFactureId AS typeId, x.lotId,
                               f.ficheverificationfactureNumero AS numero, f.ficheverificationfactureIntitule AS intitule,
                               f.ficheVerificationFactureObjet AS objet, DATE(f.ficheVerificationFactureDateEdition) AS dateEdition, f.etatId,
                               e.etatLibelle AS etat, e.etatOrdre
                        FROM ficheverificationfacture f JOIN etat e ON e.etatId = f.etatId
                        JOIN (SELECT ficheVerificationFactureReference AS id, MIN(lotReference) AS lotId FROM ligneficheverificationfacture
                              WHERE lotReference IN (:lots) GROUP BY ficheVerificationFactureReference) x ON x.id = f.ficheVerificationFactureReference
                        WHERE f.typeFicheVerificationFactureId IN (1, 2) ORDER BY f.ficheVerificationFactureReference""")
                .param("lots", lots).query(Entete.class).list().stream()
                .map(e -> new Facture(e.id(), e.typeId() == Type.ACOMPTE.id() ? Type.ACOMPTE : Type.FACTURE, e.lotId(), e.numero(), e.intitule(),
                        e.objet(), e.dateEdition(), e.etatId(), e.etat(), e.etatOrdre(), lignes.getOrDefault(e.id(), List.of())))
                .toList();
    }

    public int creer(Type type, int etatId, String numero, String intitule, String objet, LocalDate edition) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO ficheverificationfacture (typeFicheVerificationFactureId, etatId, ficheverificationfactureNumero,
                               ficheverificationfactureIntitule, ficheVerificationFactureObjet, ficheVerificationFactureDateEdition)
                        VALUES (:type, :etat, :numero, :intitule, :objet, :edition)""")
                .param("type", type.id()).param("etat", etatId).param("numero", numero).param("intitule", intitule).param("objet", objet)
                .param("edition", edition).update(cle, "ficheVerificationFactureReference");
        return cle.getKey().intValue();
    }

    /** Les colonnes héritées gardent leur sens : montants de la phase entière, puis montant TTC de la part facturée. */
    public void ajouterLigne(int factureId, Type type, int appelOffresId, PhaseMarche phase, BigDecimal tauxTva, Ligne ligne) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO ligneficheverificationfacture (ficheVerificationFactureReference, appelOffreReference, lotReference, phaseReference,
                               ligneficheverificationfactureCategorie, ligneficheverificationfacturePhasePourcentagePaiement,
                               ligneficheverificationfacturePhasePourcentageTVA, ligneFicheVerificationFactureMontant,
                               ligneFicheVerificationFacturePhaseMontantHT, ligneFicheVerificationFacturePhaseMontantTVA,
                               ligneFicheVerificationFacturePhaseMontantTTC)
                        VALUES (:facture, :ao, :lot, :phase, :categorie, :pourcentage, :tva, :montant, :ht, :montantTva, :ttc)""")
                .param("facture", factureId).param("ao", appelOffresId).param("lot", phase.lotId()).param("phase", phase.id())
                .param("categorie", type.categorie()).param("pourcentage", ligne.pourcentage()).param("tva", tauxTva)
                .param("montant", ligne.montantTtc()).param("ht", phase.montantHt()).param("montantTva", phase.montantTtc().subtract(phase.montantHt()))
                .param("ttc", phase.montantTtc()).update(cle, "ligneFicheVerificationFactureReference");
        jdbc.sql("INSERT INTO gmp_facture_ligne (ligne_id, montant_ht, montant_ttc, acomptes_ttc) VALUES (:id, :ht, :ttc, :acomptes)")
                .param("id", cle.getKey().intValue()).param("ht", ligne.montantHt()).param("ttc", ligne.montantTtc())
                .param("acomptes", ligne.acomptesTtc()).update();
    }

    public void modifier(int id, int etatId, String numero, String intitule, String objet, LocalDate edition) {
        jdbc.sql("""
                        UPDATE ficheverificationfacture SET etatId = :etat, ficheverificationfactureNumero = :numero,
                               ficheverificationfactureIntitule = :intitule, ficheVerificationFactureObjet = :objet,
                               ficheVerificationFactureDateEdition = :edition
                        WHERE ficheVerificationFactureReference = :id""")
                .param("id", id).param("etat", etatId).param("numero", numero).param("intitule", intitule).param("objet", objet)
                .param("edition", edition).update();
    }

    public void supprimer(int id) {
        jdbc.sql("""
                        DELETE g FROM gmp_facture_ligne g JOIN ligneficheverificationfacture l
                            ON l.ligneFicheVerificationFactureReference = g.ligne_id WHERE l.ficheVerificationFactureReference = :id""")
                .param("id", id).update();
        jdbc.sql("DELETE FROM ligneficheverificationfacture WHERE ficheVerificationFactureReference = :id").param("id", id).update();
        jdbc.sql("DELETE FROM ficheverificationfacture WHERE ficheVerificationFactureReference = :id").param("id", id).update();
    }
}
