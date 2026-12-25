package com.xtensus.passosyf.gmp.appelsoffres.infrastructure;

import com.xtensus.passosyf.gmp.appelsoffres.domain.Lot;
import com.xtensus.passosyf.gmp.appelsoffres.domain.Phase;
import com.xtensus.passosyf.gmp.appelsoffres.domain.SaisieLot;
import com.xtensus.passosyf.gmp.appelsoffres.domain.SaisiePhase;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Tables héritées {@code lot} et {@code phase}. */
@Repository
@RequiredArgsConstructor
public class LotJdbc {

    private static final String LOT = """
            SELECT l.lotReference AS id, l.appelOffreReference AS appelOffresId, l.lotNumOrdre AS numero, l.lotCode AS code,
                   l.lotLibelle AS libelle, l.lotObjet AS objet, l.secteurActiviteeId AS secteurId,
                   COALESCE(l.lotNombrePhases, 0) AS nombrePhases, l.lotDureeExecution AS dureeExecution,
                   CAST(l.lotMontantHT AS DECIMAL(20, 3)) AS montantHt, l.tauxTVAId AS tvaId,
                   CAST(l.lotMontantTTC AS DECIMAL(20, 3)) AS montantTtc, CAST(l.lotPourcenntageNoteTechnique AS CHAR) AS noteTechnique,
                   e.etatLibelle AS etat, (SELECT COUNT(*) FROM phase p WHERE p.lotReference = l.lotReference) AS phasesSaisies
            FROM lot l JOIN etat e ON e.etatId = l.etatId\s""";

    private static final String PHASE = """
            SELECT p.phaseReference AS id, p.lotReference AS lotId, p.phaseNumOrdre AS numero, p.phaseCode AS code,
                   p.phaseLibelle AS libelle, p.phaseObjet AS objet, CAST(p.phaseMontantHT AS DECIMAL(20, 3)) AS montantHt,
                   p.tauxTVAId AS tvaId, CAST(p.phaseMontantTTC AS DECIMAL(20, 3)) AS montantTtc, e.etatLibelle AS etat
            FROM phase p JOIN etat e ON e.etatId = p.etatId\s""";

    private final JdbcClient jdbc;

    /** Sans les avenants : l'ancienne application les range parmi les lots, mais ils appartiennent au contrat. */
    public List<Lot> lots(int appelOffresId) {
        return jdbc.sql(LOT + "WHERE l.appelOffreReference = :id AND COALESCE(l.lotType, '') <> 'Avenant' ORDER BY l.lotNumOrdre, l.lotReference").param("id", appelOffresId)
                .query(Lot.class).list();
    }

    public Optional<Lot> lot(int id) {
        return jdbc.sql(LOT + "WHERE l.lotReference = :id AND COALESCE(l.lotType, '') <> 'Avenant'").param("id", id).query(Lot.class).optional();
    }

    public boolean codeUtilise(String code, int saufId) {
        return !jdbc.sql("SELECT 1 FROM lot WHERE lotCode = :code AND lotReference <> :id").param("code", code).param("id", saufId)
                .query(Integer.class).list().isEmpty();
    }

    public void creer(int appelOffresId, SaisieLot s, int numero, BigDecimal ttc, BigDecimal note, int etatId) {
        jdbc.sql("""
                        INSERT INTO lot (appelOffreReference, lotNumOrdre, lotType, lotEtatFinancier, lotEtatTechnique, etatId,
                               lotCode, lotLibelle, lotObjet, secteurActiviteeId, lotNombrePhases, lotDureeExecution, lotMontantHT,
                               tauxTVAId, lotMontantTTC, lotPourcenntageNoteTechnique)
                        VALUES (:ao, :numero, 'Lot', 'A faire', 'A faire', :etat, :code, :libelle, :objet, :secteur, :phases, :duree,
                                :ht, :tva, :ttc, :note)""")
                .param("ao", appelOffresId).param("numero", numero).param("etat", etatId).param("code", s.code().strip())
                .param("libelle", s.libelle().strip()).param("objet", s.objet().strip()).param("secteur", s.secteurId())
                .param("phases", s.nombrePhases()).param("duree", s.dureeExecution()).param("ht", s.montantHt())
                .param("tva", s.tvaId()).param("ttc", ttc).param("note", note).update();
    }

    public void modifier(int id, SaisieLot s, BigDecimal ttc, BigDecimal note) {
        jdbc.sql("""
                        UPDATE lot SET lotCode = :code, lotLibelle = :libelle, lotObjet = :objet, secteurActiviteeId = :secteur,
                               lotNombrePhases = :phases, lotDureeExecution = :duree, lotMontantHT = :ht, tauxTVAId = :tva,
                               lotMontantTTC = :ttc, lotPourcenntageNoteTechnique = :note
                        WHERE lotReference = :id""")
                .param("id", id).param("code", s.code().strip()).param("libelle", s.libelle().strip())
                .param("objet", s.objet().strip()).param("secteur", s.secteurId()).param("phases", s.nombrePhases())
                .param("duree", s.dureeExecution()).param("ht", s.montantHt()).param("tva", s.tvaId()).param("ttc", ttc)
                .param("note", note).update();
    }

    public void supprimer(int id) {
        jdbc.sql("DELETE FROM lot WHERE lotReference = :id").param("id", id).update();
    }

    public List<Phase> phases(int lotId) {
        return jdbc.sql(PHASE + "WHERE p.lotReference = :id ORDER BY p.phaseNumOrdre, p.phaseReference").param("id", lotId)
                .query(Phase.class).list();
    }

    public void creerPhase(Lot lot, SaisiePhase s, int numero, BigDecimal ttc, int etatId) {
        jdbc.sql("""
                        INSERT INTO phase (appelOffreReference, lotReference, phaseNumOrdre, etatId, phaseCode, phaseLibelle, phaseObjet,
                               phaseMontantHT, tauxTVAId, phaseMontantTTC, phaseAvancementTravauxPourcentage,
                               phasePourcentagePaiementAcompte, phasePourcentagePaiement)
                        VALUES (:ao, :lot, :numero, :etat, :code, :libelle, :objet, :ht, :tva, :ttc, 0, 0, 0)""")
                .param("ao", lot.appelOffresId()).param("lot", lot.id()).param("numero", numero).param("etat", etatId)
                .param("code", s.code().strip()).param("libelle", s.libelle().strip()).param("objet", s.objet().strip())
                .param("ht", s.montantHt()).param("tva", s.tvaId()).param("ttc", ttc).update();
    }

    public void modifierPhase(int id, SaisiePhase s, BigDecimal ttc) {
        jdbc.sql("""
                        UPDATE phase SET phaseCode = :code, phaseLibelle = :libelle, phaseObjet = :objet, phaseMontantHT = :ht,
                               tauxTVAId = :tva, phaseMontantTTC = :ttc
                        WHERE phaseReference = :id""")
                .param("id", id).param("code", s.code().strip()).param("libelle", s.libelle().strip())
                .param("objet", s.objet().strip()).param("ht", s.montantHt()).param("tva", s.tvaId()).param("ttc", ttc).update();
    }

    public void supprimerPhase(int id) {
        jdbc.sql("DELETE FROM phase WHERE phaseReference = :id").param("id", id).update();
    }
}
