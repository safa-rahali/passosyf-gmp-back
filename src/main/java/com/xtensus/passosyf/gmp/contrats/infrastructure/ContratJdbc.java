package com.xtensus.passosyf.gmp.contrats.infrastructure;

import com.xtensus.passosyf.gmp.contrats.Marches;
import com.xtensus.passosyf.gmp.contrats.domain.Contrat;
import com.xtensus.passosyf.gmp.depouillement.Attributions.PhaseAttribuee;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Table héritée {@code marche}, complétée par {@code gmp_marche} et {@code gmp_marche_phase} (montants exacts). */
@Repository
@RequiredArgsConstructor
public class ContratJdbc {

    /** Un contrat hérité tient son titulaire du résultat du dépouillement de ses lots. */
    private static final String SELECTION = """
            SELECT m.marcheReference AS id, m.marcheContratCode AS code, m.marcheLibelle AS libelle, m.marcheObjetContrat AS objet,
                   a.appeloffresId AS appelOffresId, a.appelOffreCode AS appelOffresCode, a.appelOffreIntitule AS appelOffresIntitule,
                   COALESCE(g.fournisseur_id, (SELECT MIN(s.soumissionnaireReference) FROM resultat r
                       JOIN soumission s ON s.soumissionReference = r.soumissionReference
                       JOIN lot x ON x.lotReference = r.resultatReferenceLot WHERE x.marcheReference = m.marcheReference)) AS fournisseurId,
                   m.etatId, e.etatOrdre, e.etatLibelle AS etat, DATE(m.marcheDateSignatureSoumissionnaire) AS dateSignature,
                   DATE(m.marcheDateInsertionSysteme) AS dateCreation, l.nombreLots,
                   COALESCE(p.ht, CAST(NULLIF(m.marcheMontantHTMarcheAttribue, 0) AS DECIMAL(20, 3))) AS montantHt,
                   COALESCE(p.ttc, CAST(COALESCE(NULLIF(m.marcheMontantTTCMarcheAttribue, 0), m.marcheMontantTTC) AS DECIMAL(20, 3))) AS montantTtc,
                   o.motifLibelle AS motifResiliation, DATE(m.marcheDateResiliation) AS dateResiliation,
                   m.marcheObjetResiliation AS objetResiliation, g.notifie_le AS notifieLe
            FROM marche m
            JOIN (SELECT marcheReference, MIN(appelOffreReference) AS ao, COUNT(*) AS nombreLots FROM lot
                  WHERE marcheReference IS NOT NULL AND COALESCE(lotType, '') <> 'Avenant' GROUP BY marcheReference) l ON l.marcheReference = m.marcheReference
            JOIN appeloffres a ON a.appeloffresId = l.ao
            JOIN etat e ON e.etatId = m.etatId
            LEFT JOIN motif o ON o.motifId = m.motifId
            LEFT JOIN gmp_marche g ON g.marche_id = m.marcheReference
            LEFT JOIN (SELECT marche_id, SUM(montant_ht) AS ht, SUM(montant_ttc) AS ttc FROM gmp_marche_phase GROUP BY marche_id) p
                   ON p.marche_id = m.marcheReference\s""";

    private final JdbcClient jdbc;

    /** Montants d'un lot du contrat. */
    public record MontantLot(int lotId, BigDecimal montantHt, BigDecimal montantTtc) {
    }

    public List<Contrat> lister() {
        return jdbc.sql(SELECTION + "ORDER BY m.marcheReference DESC").query(Contrat.class).list();
    }

    public Optional<Contrat> trouver(int id) {
        return jdbc.sql(SELECTION + "WHERE m.marcheReference = :id").param("id", id).query(Contrat.class).optional();
    }

    public List<MontantLot> montants(int marcheId) {
        return jdbc.sql("""
                        SELECT l.lotReference AS lotId, COALESCE(p.ht, CAST(l.lotMontantHTMarcheAttribue AS DECIMAL(20, 3))) AS montantHt,
                               COALESCE(p.ttc, CAST(l.lotMontantTTCMarcheAttribue AS DECIMAL(20, 3))) AS montantTtc
                        FROM lot l LEFT JOIN (SELECT x.lotReference, SUM(g.montant_ht) AS ht, SUM(g.montant_ttc) AS ttc FROM gmp_marche_phase g
                            JOIN phase x ON x.phaseReference = g.phase_id GROUP BY x.lotReference) p ON p.lotReference = l.lotReference
                        WHERE l.marcheReference = :id""").param("id", marcheId).query(MontantLot.class).list();
    }

    /** Montants exacts des phases, sans les avenants ; vides pour un contrat hérité. */
    public List<Marches.MontantPhase> montantsPhases(int marcheId) {
        return jdbc.sql("SELECT phase_id AS phaseId, montant_ht AS montantHt, montant_ttc AS montantTtc FROM gmp_marche_phase WHERE marche_id = :id")
                .param("id", marcheId).query(Marches.MontantPhase.class).list();
    }

    public void changerEtat(int id, int etatId) {
        jdbc.sql("UPDATE marche SET etatId = :etat WHERE marcheReference = :id").param("etat", etatId).param("id", id).update();
    }

    public void verrouiller(int id) {
        jdbc.sql("SELECT marcheReference FROM marche WHERE marcheReference = :id FOR UPDATE").param("id", id).query(Integer.class).optional();
    }

    public boolean codeUtilise(String code, int saufId) {
        return jdbc.sql("""
                        SELECT EXISTS (SELECT 1 FROM marche WHERE TRIM(marcheContratCode) = :code AND marcheReference <> :id)
                            OR EXISTS (SELECT 1 FROM gmp_marche WHERE code = :code AND marche_id <> :id)""")
                .param("code", code).param("id", saufId).query(Boolean.class).single();
    }

    public int creer(int appelOffresId, String code, String libelle, String objet, LocalDate signature, int etatId, int nombreLots,
                     int fournisseurId, List<PhaseAttribuee> phases, LocalDateTime date, String utilisateur) {
        BigDecimal ht = phases.stream().map(PhaseAttribuee::montantHt).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal ttc = phases.stream().map(PhaseAttribuee::montantTtc).reduce(BigDecimal.ZERO, BigDecimal::add);
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO marche (etatId, natureId, marcheLibelle, marcheObjetContrat, marcheContratCode, marcheNombreLots,
                               marcheDateSignatureSoumissionnaire, marcheDateSignatureMaitreOuvrage, marcheDateInsertionSysteme, marcheMontantTTC,
                               marcheMontantHTMarcheAttribue, marcheMontantTTCMarcheAttribue, marcheAvenantMaxPourcentage,
                               marchePenaliteRetardPourcentageJournalier, marchePenaliteRetardPlafond, marcheModeRembourssementAvance)
                        SELECT :etat, natureId, :libelle, :objet, :code, :lots, :signature, :signature, :date, :ttc, :ht, :ttc, 0, 0, 0, 0
                        FROM appeloffres WHERE appeloffresId = :ao""")
                .param("etat", etatId).param("libelle", libelle).param("objet", objet).param("code", code).param("lots", nombreLots)
                .param("signature", signature).param("date", date).param("ht", ht).param("ttc", ttc).param("ao", appelOffresId)
                .update(cle, "marcheReference");
        int id = cle.getKey().intValue();
        jdbc.sql("INSERT INTO gmp_marche (marche_id, code, fournisseur_id, cree_le, cree_par) VALUES (:id, :code, :fournisseur, :date, :par)")
                .param("id", id).param("code", code).param("fournisseur", fournisseurId).param("date", date).param("par", utilisateur).update();
        for (PhaseAttribuee p : phases) {
            jdbc.sql("INSERT INTO gmp_marche_phase (phase_id, marche_id, tva_id, montant_ht, montant_ttc) VALUES (:phase, :id, :tva, :ht, :ttc)")
                    .param("phase", p.phaseId()).param("id", id).param("tva", p.tvaId()).param("ht", p.montantHt())
                    .param("ttc", p.montantTtc()).update();
        }
        return id;
    }

    public void modifier(int id, String code, String libelle, String objet, LocalDate signature) {
        jdbc.sql("""
                        UPDATE marche SET marcheContratCode = :code, marcheLibelle = :libelle, marcheObjetContrat = :objet,
                               marcheDateSignatureSoumissionnaire = :signature, marcheDateSignatureMaitreOuvrage = :signature
                        WHERE marcheReference = :id""")
                .param("id", id).param("code", code).param("libelle", libelle).param("objet", objet).param("signature", signature).update();
        jdbc.sql("UPDATE gmp_marche SET code = :code WHERE marche_id = :id").param("code", code).param("id", id).update();
    }

    public void resilier(int id, int etatId, int motifId, LocalDate date, String objet) {
        jdbc.sql("""
                        UPDATE marche SET etatId = :etat, motifId = :motif, marcheDateResiliation = :date, marcheObjetResiliation = :objet
                        WHERE marcheReference = :id""")
                .param("id", id).param("etat", etatId).param("motif", motifId).param("date", date).param("objet", objet).update();
    }

    public void noterAnnonce(int id, LocalDateTime date) {
        jdbc.sql("UPDATE gmp_marche SET notifie_le = :date WHERE marche_id = :id").param("date", date).param("id", id).update();
    }

    public boolean aDesElementsLies(int id) {
        return jdbc.sql("""
                        SELECT EXISTS (SELECT 1 FROM cautiondefinitive WHERE marcheReference = :id)
                            OR EXISTS (SELECT 1 FROM decomptedefinitif WHERE marcheReference = :id)
                            OR EXISTS (SELECT 1 FROM pvmarche WHERE marcheId = :id)
                            OR EXISTS (SELECT 1 FROM avance a JOIN lot l ON l.lotReference = a.lotReference WHERE l.marcheReference = :id)
                            OR EXISTS (SELECT 1 FROM ordreservice o JOIN lot l ON l.lotReference = o.lotReference WHERE l.marcheReference = :id)
                            OR EXISTS (SELECT 1 FROM lot WHERE marcheReference = :id AND lotType = 'Avenant')
                            OR EXISTS (SELECT 1 FROM gmp_document_lien k JOIN document d ON d.documentId = k.document_id
                                       WHERE k.type = 'MARCHE' AND k.element_id = :id AND d.documentSupprime = 1)""")
                .param("id", id).query(Boolean.class).single();
    }

    public void supprimer(int id) {
        jdbc.sql("DELETE FROM gmp_marche_phase WHERE marche_id = :id").param("id", id).update();
        jdbc.sql("DELETE FROM gmp_marche WHERE marche_id = :id").param("id", id).update();
        jdbc.sql("DELETE FROM marche WHERE marcheReference = :id").param("id", id).update();
    }
}
