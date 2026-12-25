package com.xtensus.passosyf.gmp.depouillement.infrastructure;

import com.xtensus.passosyf.gmp.depouillement.domain.OffreLot;
import com.xtensus.passosyf.gmp.depouillement.domain.OffreLot.Ligne;
import com.xtensus.passosyf.gmp.depouillement.domain.Ordre;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/**
 * Tables héritées des soumissions et de leurs détails. Les critères y sont désignés par leur libellé.
 * Les montants exacts sont dans {@code gmp_offre_phase} ; les colonnes FLOAT restent alimentées.
 */
@Repository
@RequiredArgsConstructor
public class DepouillementJdbc {

    /** Identifiants écrits dans l'ancien code : état d'une soumission enregistrée, note technique saisie. */
    private static final int ETAT_SOUMISSION = 48;
    private static final int NOTE_SAISIE = 10;

    private final JdbcClient jdbc;

    /** @param administratif « ok », « out », ou vide avant l'examen */
    public record Soumission(int id, int fournisseurId, String administratif) {
    }

    public record Piece(int soumissionId, String critere) {
    }

    public record Note(int soumissionId, int lotId, String critere, String note) {
    }

    public record LigneOffre(int soumissionId, int phaseId, int tvaId, BigDecimal montantHt, BigDecimal montantTtc) {
    }

    /** @param type 1 administratif, 2 technique, 3 financier */
    public record DocumentSoumission(int id, int soumissionId, int type, String nom, String objet, LocalDate date) {
    }

    /** @param soumissionId vide pour un lot infructueux */
    public record Decision(int lotId, Integer soumissionId, String motif) {
    }

    public Optional<Ordre> ordre(int appelOffresId) {
        return jdbc.sql("SELECT ordre FROM gmp_depouillement WHERE appel_offres_id = :id").param("id", appelOffresId)
                .query(String.class).optional().map(Ordre::valueOf);
    }

    public void ouvrir(int appelOffresId, Ordre ordre, LocalDateTime date, String utilisateur) {
        jdbc.sql("INSERT INTO gmp_depouillement (appel_offres_id, ordre, ouvert_le, ouvert_par) VALUES (:id, :ordre, :date, :par)")
                .param("id", appelOffresId).param("ordre", ordre.name()).param("date", date).param("par", utilisateur).update();
    }

    public List<Soumission> soumissions(int appelOffresId) {
        return jdbc.sql("""
                        SELECT soumissionReference AS id, soumissionnaireReference AS fournisseurId,
                               soumissionEtatDepouillementAdministratif AS administratif
                        FROM soumission WHERE appelOffreReference = :id ORDER BY soumissionReference""")
                .param("id", appelOffresId).query(Soumission.class).list();
    }

    public int fournisseursAvecSoumission(List<Integer> appelsOffres) {
        return appelsOffres.isEmpty() ? 0 : jdbc.sql("""
                        SELECT COUNT(DISTINCT soumissionnaireReference) FROM soumission WHERE appelOffreReference IN (:ids)""")
                .param("ids", appelsOffres).query(Integer.class).single();
    }

    public int creerSoumission(int appelOffresId, int fournisseurId, String designation) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO soumission (appelOffreReference, soumissionnaireReference, etatId, soumissionRefLot, soumissionCommentaire)
                        VALUES (:ao, :fournisseur, :etat, 0, LEFT(:designation, 254))""")
                .param("ao", appelOffresId).param("fournisseur", fournisseurId).param("etat", ETAT_SOUMISSION)
                .param("designation", designation).update(cle);
        return cle.getKey().intValue();
    }

    public List<Piece> pieces(int appelOffresId) {
        return jdbc.sql("""
                        SELECT d.soumissionReference AS soumissionId, d.detailAdministratifLibelle AS critere
                        FROM detailadministratif d JOIN soumission s ON s.soumissionReference = d.soumissionReference
                        WHERE s.appelOffreReference = :id""").param("id", appelOffresId).query(Piece.class).list();
    }

    public void remplacerPieces(int soumissionId, List<String> criteres, boolean complet) {
        jdbc.sql("DELETE FROM detailadministratif WHERE soumissionReference = :id").param("id", soumissionId).update();
        for (int i = 0; i < criteres.size(); i++) {
            jdbc.sql("""
                            INSERT INTO detailadministratif (detailAdministratifReference, soumissionReference, detailAdministratifLibelle)
                            VALUES (:numero, :id, :critere)""")
                    .param("numero", i + 1).param("id", soumissionId).param("critere", criteres.get(i)).update();
        }
        noterEtat(soumissionId, "soumissionEtatDepouillementAdministratif", complet);
    }

    public List<Note> notes(int appelOffresId) {
        return jdbc.sql("""
                        SELECT d.soumissionReference AS soumissionId, d.detailTechniqueRefLot AS lotId, d.detailTechniqueLibelle AS critere,
                               d.detailTechniqueDescription AS note
                        FROM detailtechnique d JOIN soumission s ON s.soumissionReference = d.soumissionReference
                        WHERE s.appelOffreReference = :id AND d.detailTechniqueRefLot IS NOT NULL""")
                .param("id", appelOffresId).query(Note.class).list();
    }

    /** @param criteres libellés, dans l'ordre des notes ; vide pour retirer l'évaluation */
    public void remplacerNotes(int appelOffresId, int lotId, int fournisseurId, OffreLot offre, List<String> criteres, List<Integer> notes) {
        int soumission = offre.soumissionId();
        jdbc.sql("DELETE FROM detailtechnique WHERE soumissionReference = :id AND detailTechniqueRefLot = :lot")
                .param("id", soumission).param("lot", lotId).update();
        jdbc.sql("DELETE FROM depouillementtechnique WHERE depouillementTechnique_refSoumission = :id AND depouillementTechnique_refLot = :lot")
                .param("id", soumission).param("lot", lotId).update();
        if (criteres.isEmpty()) {
            return;
        }
        int numero = jdbc.sql("SELECT COALESCE(MAX(detailTechniqueReference), 0) FROM detailtechnique WHERE soumissionReference = :id")
                .param("id", soumission).query(Integer.class).single();
        for (int i = 0; i < criteres.size(); i++) {
            jdbc.sql("""
                            INSERT INTO detailtechnique (detailTechniqueReference, soumissionReference, detailTechniqueRefLot,
                                   detailTechniqueLibelle, detailTechniqueDescription)
                            VALUES (:numero, :id, :lot, :critere, :note)""")
                    .param("numero", ++numero).param("id", soumission).param("lot", lotId).param("critere", criteres.get(i))
                    .param("note", String.valueOf(notes.get(i))).update();
        }
        jdbc.sql("""
                        INSERT INTO depouillementtechnique (depouillementTechnique_refAO, depouillementTechnique_refLot,
                               depouillementTechnique_refSoumissionnaire, depouillementTechnique_refSoumission, depouillementTechnique_NoteTechnique,
                               depouillementTechnique_PourcentageNoteTechnique, depouillementTechnique_Etat_Soumission)
                        VALUES (:ao, :lot, :fournisseur, :id, :note, :pourcentage,
                               (SELECT LEFT(etat_secondaire_disgnation, 45) FROM etat_secondaire WHERE etat_secondaire_id = :etat))""")
                .param("ao", appelOffresId).param("lot", lotId).param("fournisseur", fournisseurId).param("id", soumission)
                .param("note", offre.total()).param("pourcentage", offre.pourcentage()).param("etat", NOTE_SAISIE).update();
    }

    /** Une offre saisie dans l'ancienne application n'a que ses montants en FLOAT. */
    public List<LigneOffre> lignes(int appelOffresId) {
        return jdbc.sql("""
                        SELECT d.soumissionReference AS soumissionId, o.phaseId, COALESCE(g.tva_id, o.tvaId) AS tvaId,
                               COALESCE(g.montant_ht, CAST(o.detaisOffreFinancierMontantHT AS DECIMAL(20, 3))) AS montantHt,
                               COALESCE(g.montant_ttc, CAST(o.detaisOffreFinancierMontantTTC AS DECIMAL(20, 3))) AS montantTtc
                        FROM detailsoffrefinancier o JOIN detailfinancier d ON d.detailFinancierReference = o.detailsFinancierId
                        JOIN soumission s ON s.soumissionReference = d.soumissionReference
                        LEFT JOIN gmp_offre_phase g ON g.soumission_id = d.soumissionReference AND g.phase_id = o.phaseId
                        WHERE s.appelOffreReference = :id ORDER BY o.detaisOffreFinancierId""")
                .param("id", appelOffresId).query(LigneOffre.class).list();
    }

    /** @param offre lignes vides pour retirer l'offre */
    public void remplacerOffre(int appelOffresId, int lotId, OffreLot offre) {
        int soumission = offre.soumissionId();
        jdbc.sql("""
                        DELETE g FROM gmp_offre_phase g JOIN phase p ON p.phaseReference = g.phase_id
                        WHERE g.soumission_id = :id AND p.lotReference = :lot""").param("id", soumission).param("lot", lotId).update();
        jdbc.sql("""
                        DELETE o FROM detailsoffrefinancier o JOIN detailfinancier d ON d.detailFinancierReference = o.detailsFinancierId
                        WHERE d.soumissionReference = :id AND d.detailFinancierRefLot = :lot""").param("id", soumission).param("lot", lotId).update();
        jdbc.sql("DELETE FROM detailfinancier WHERE soumissionReference = :id AND detailFinancierRefLot = :lot")
                .param("id", soumission).param("lot", lotId).update();
        if (!offre.chiffree()) {
            return;
        }
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO detailfinancier (soumissionReference, detailFinancierMontant, detailFinancierRefLot) VALUES (:id, :montant, :lot)")
                .param("id", soumission).param("montant", offre.montantTtc()).param("lot", lotId).update(cle);
        for (Ligne l : offre.lignes()) {
            jdbc.sql("""
                            INSERT INTO detailsoffrefinancier (detailsFinancierId, soumissionId, tvaId, phaseId, appelOffreId, lotId,
                                   detaisOffreFinancierMontantHT, detaisOffreFinancierValeurTVA, detaisOffreFinancierMontantTTC)
                            VALUES (:detail, :id, :tva, :phase, :ao, :lot, :ht, :valeurTva, :ttc)""")
                    .param("detail", cle.getKey().intValue()).param("id", soumission).param("tva", l.tvaId()).param("phase", l.phaseId())
                    .param("ao", appelOffresId).param("lot", lotId).param("ht", l.montantHt())
                    .param("valeurTva", l.montantTtc().subtract(l.montantHt())).param("ttc", l.montantTtc()).update();
            jdbc.sql("""
                            INSERT INTO gmp_offre_phase (soumission_id, phase_id, tva_id, montant_ht, montant_ttc)
                            VALUES (:id, :phase, :tva, :ht, :ttc)""")
                    .param("id", soumission).param("phase", l.phaseId()).param("tva", l.tvaId()).param("ht", l.montantHt())
                    .param("ttc", l.montantTtc()).update();
        }
    }

    public void noterEtatTechnique(int soumissionId, boolean retenue) {
        noterEtat(soumissionId, "soumissionEtatDepouillementTechnique", retenue);
    }

    public void noterEtatFinancier(int soumissionId, boolean retenue) {
        noterEtat(soumissionId, "soumissionEtatDepouillementFinanciere", retenue);
    }

    private void noterEtat(int soumissionId, String colonne, boolean retenue) {
        jdbc.sql("UPDATE soumission SET " + colonne + " = :etat, soumissionEtatGlobal = :etat WHERE soumissionReference = :id")
                .param("etat", retenue ? "ok" : "out").param("id", soumissionId).update();
    }

    public List<DocumentSoumission> documents(int appelOffresId) {
        return jdbc.sql("""
                        SELECT d.soumissionDocumentId AS id, d.soumissionReference AS soumissionId, d.soumissionDocumentTypeReference AS type,
                               d.soumissionDocumentNom AS nom, d.soumissionDocumentObjet AS objet, DATE(d.soumissionDocumentDateInsertion) AS date
                        FROM soumissiondocument d JOIN soumission s ON s.soumissionReference = d.soumissionReference
                        WHERE s.appelOffreReference = :id AND COALESCE(d.soumissionDocumentSupprime, 0) = 0
                          AND d.soumissionDocumentTypeReference IS NOT NULL ORDER BY d.soumissionDocumentId""")
                .param("id", appelOffresId).query(DocumentSoumission.class).list();
    }

    public List<Decision> decisions(int appelOffresId) {
        return jdbc.sql("""
                        SELECT l.lotReference AS lotId, r.soumissionReference AS soumissionId, d.motif
                        FROM lot l LEFT JOIN gmp_decision_lot d ON d.lot_id = l.lotReference
                        LEFT JOIN resultat r ON r.resultatReference = COALESCE(d.resultat_id,
                            (SELECT MIN(x.resultatReference) FROM resultat x WHERE x.resultatReferenceLot = l.lotReference))
                        WHERE l.appelOffreReference = :id AND (d.lot_id IS NOT NULL OR r.resultatReference IS NOT NULL)""")
                .param("id", appelOffresId).query(Decision.class).list();
    }

    /** @param gagnante vide pour un lot infructueux */
    public void decider(int lotId, Optional<OffreLot> gagnante, String motif, LocalDateTime date, String utilisateur) {
        Integer resultat = gagnante.map(offre -> {
            GeneratedKeyHolder cle = new GeneratedKeyHolder();
            jdbc.sql("""
                            INSERT INTO resultat (soumissionReference, resultatType, resultatEtat, resultatNote, resultatReferenceLot)
                            VALUES (:soumission, 'Accepter', 'actif', :note, :lot)""")
                    .param("soumission", offre.soumissionId()).param("note", offre.pourcentage()).param("lot", lotId).update(cle);
            return cle.getKey().intValue();
        }).orElse(null);
        jdbc.sql("INSERT INTO gmp_decision_lot (lot_id, resultat_id, motif, decide_le, decide_par) VALUES (:lot, :resultat, :motif, :date, :par)")
                .param("lot", lotId).param("resultat", resultat).param("motif", motif).param("date", date).param("par", utilisateur).update();
    }
}
