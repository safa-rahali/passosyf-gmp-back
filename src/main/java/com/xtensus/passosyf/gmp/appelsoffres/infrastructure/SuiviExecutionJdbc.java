package com.xtensus.passosyf.gmp.appelsoffres.infrastructure;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.LotMarche;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.PhaseMarche;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.ReceptionLot;
import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.SaisieAvenant;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Colonnes de {@code lot} et {@code phase} remplies pendant l'exécution, et lots de type « Avenant ». */
@Repository
@RequiredArgsConstructor
public class SuiviExecutionJdbc {

    /** Libellé posé par l'ancienne application devant ceux de l'avenant. */
    private static final String PREFIXE_PHASE = "PhaseAvenant_";

    private final JdbcClient jdbc;

    public List<LotMarche> lots(int marcheId) {
        return jdbc.sql("""
                        SELECT l.lotReference AS id, l.lotNumOrdre AS numero, l.lotCode AS code, l.lotLibelle AS libelle, l.lotObjet AS objet,
                               COALESCE(l.lotType, '') = 'Avenant' AS avenant, l.secteurActiviteeId AS secteurId, l.tauxTVAId AS tvaId,
                               l.lotDureeExecution AS dureeExecution, e.etatOrdre, e.etatLibelle AS etat
                        FROM lot l JOIN etat e ON e.etatId = l.etatId WHERE l.marcheReference = :id
                        ORDER BY avenant, l.lotNumOrdre, l.lotReference""").param("id", marcheId).query(LotMarche.class).list();
    }

    /** Un avenant n'a que les colonnes de l'estimation. La durée du lot vaut pour sa phase quand elle est seule. */
    public List<PhaseMarche> phases(int marcheId) {
        return jdbc.sql("""
                        SELECT p.phaseReference AS id, p.lotReference AS lotId, p.phaseNumOrdre AS numero, p.phaseCode AS code, p.phaseLibelle AS libelle,
                               e.etatOrdre, e.etatLibelle AS etat,
                               CAST(COALESCE(NULLIF(p.phaseMontantHTMarcheAttribue, 0), p.phaseMontantHT) AS DECIMAL(20, 3)) AS montantHt,
                               CAST(COALESCE(NULLIF(p.phaseMontantTTCMarcheAttribue, 0), p.phaseMontantTTC) AS DECIMAL(20, 3)) AS montantTtc,
                               COALESCE(p.phaseDureeExecution, IF(COUNT(*) OVER (PARTITION BY p.lotReference) = 1, l.lotDureeExecution, NULL)) AS dureePrevue,
                               CAST(COALESCE(p.phaseAvancementTravauxPourcentage, 0) AS DECIMAL(6, 2)) AS avancement,
                               DATE(p.phaseDateDemarrage) AS dateDemarrage, DATE(p.phaseDateFinalisationReelle) AS dateFinalisation,
                               DATE(p.phaseDateValidationReelle) AS dateValidation, p.phasePenaliteRetardNombreJours AS ecartJours
                        FROM phase p JOIN lot l ON l.lotReference = p.lotReference JOIN etat e ON e.etatId = p.etatId
                        WHERE l.marcheReference = :id ORDER BY p.phaseNumOrdre, p.phaseReference""")
                .param("id", marcheId).query(PhaseMarche.class).list();
    }

    public List<ReceptionLot> receptions(int marcheId) {
        return jdbc.sql("""
                        SELECT lotReference AS lotId, DATE(lotDateReceptionProvisoire) AS provisoire, DATE(lotDateReceptionDefinitive) AS definitive,
                               contratDureeGarantie AS garantieJours
                        FROM lot WHERE marcheReference = :id""").param("id", marcheId).query(ReceptionLot.class).list();
    }

    public void receptionnerProvisoirement(int lotId, LocalDate date, int ecartJours) {
        jdbc.sql("UPDATE lot SET lotDateReceptionProvisoire = :date, lotTotalPenaliteRetard = :ecart WHERE lotReference = :id")
                .param("date", date).param("ecart", ecartJours).param("id", lotId).update();
    }

    public void receptionnerDefinitivement(int lotId, LocalDate date) {
        jdbc.sql("UPDATE lot SET lotDateReceptionDefinitive = :date WHERE lotReference = :id").param("date", date).param("id", lotId).update();
    }

    public void demarrer(int phaseId, LocalDate date) {
        jdbc.sql("UPDATE phase SET phaseDateDemarrage = :date WHERE phaseReference = :id").param("date", date).param("id", phaseId).update();
    }

    public void suivre(int phaseId, BigDecimal avancement, Integer dureePrevue) {
        jdbc.sql("UPDATE phase SET phaseAvancementTravauxPourcentage = :avancement, phaseDureeExecution = :duree WHERE phaseReference = :id")
                .param("avancement", avancement).param("duree", dureePrevue).param("id", phaseId).update();
    }

    public void finaliser(int phaseId, LocalDate date, LocalDateTime saisie) {
        jdbc.sql("""
                        UPDATE phase SET phaseAvancementTravauxPourcentage = 100, phaseDateFinalisationReelle = :date,
                               phaseDateFinalisationSystem = :saisie WHERE phaseReference = :id""")
                .param("date", date).param("saisie", saisie).param("id", phaseId).update();
    }

    public void valider(int phaseId, LocalDate date, LocalDateTime saisie, int ecartJours) {
        jdbc.sql("""
                        UPDATE phase SET phaseDateValidationReelle = :date, phaseDateValidationSystem = :saisie,
                               phasePenaliteRetardNombreJours = :ecart WHERE phaseReference = :id""")
                .param("date", date).param("saisie", saisie).param("ecart", ecartJours).param("id", phaseId).update();
    }

    public void noterAcomptes(int phaseId, BigDecimal pourcentage) {
        jdbc.sql("UPDATE phase SET phasePourcentagePaiementAcompte = :pourcentage WHERE phaseReference = :id")
                .param("pourcentage", pourcentage).param("id", phaseId).update();
    }

    public void changerEtatPhase(int phaseId, int etatId) {
        jdbc.sql("UPDATE phase SET etatId = :etat WHERE phaseReference = :id").param("etat", etatId).param("id", phaseId).update();
    }

    public void changerEtatLot(int lotId, int etatId) {
        jdbc.sql("UPDATE lot SET etatId = :etat WHERE lotReference = :id").param("etat", etatId).param("id", lotId).update();
    }

    public int creerLotAvenant(int appelOffresId, int marcheId, int numero, SaisieAvenant s, BigDecimal note, int etatId) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO lot (appelOffreReference, marcheReference, lotNumOrdre, lotType, lotEtatFinancier, lotEtatTechnique, etatId,
                               lotCode, lotLibelle, lotObjet, secteurActiviteeId, lotNombrePhases, lotDureeExecution, lotMontantHT, tauxTVAId,
                               lotMontantTTC, lotPourcenntageNoteTechnique)
                        VALUES (:ao, :marche, :numero, 'Avenant', 'A faire', 'A faire', :etat, :code, :libelle, :objet, :secteur, 1, :duree, :ht,
                                :tva, :ttc, :note)""")
                .param("ao", appelOffresId).param("marche", marcheId).param("numero", numero).param("etat", etatId).param("code", s.code())
                .param("libelle", s.libelle()).param("objet", s.objet()).param("secteur", s.secteurId()).param("duree", s.dureeExecution())
                .param("ht", s.montantHt()).param("tva", s.tvaId()).param("ttc", s.montantTtc()).param("note", note)
                .update(cle, "lotReference");
        return cle.getKey().intValue();
    }

    public int creerPhaseAvenant(int appelOffresId, int lotId, SaisieAvenant s, int etatId) {
        GeneratedKeyHolder cle = new GeneratedKeyHolder();
        jdbc.sql("""
                        INSERT INTO phase (appelOffreReference, lotReference, phaseNumOrdre, etatId, phaseCode, phaseLibelle, phaseObjet,
                               phaseMontantHT, tauxTVAId, phaseMontantTTC, phaseDureeExecution, phaseAvancementTravauxPourcentage,
                               phasePourcentagePaiementAcompte, phasePourcentagePaiement)
                        VALUES (:ao, :lot, 1, :etat, :code, :libelle, :objet, :ht, :tva, :ttc, :duree, 0, 0, 0)""")
                .param("ao", appelOffresId).param("lot", lotId).param("etat", etatId).param("code", PREFIXE_PHASE + s.code())
                .param("libelle", PREFIXE_PHASE + s.libelle()).param("objet", PREFIXE_PHASE + s.objet()).param("ht", s.montantHt())
                .param("tva", s.tvaId()).param("ttc", s.montantTtc()).param("duree", s.dureeExecution()).update(cle, "phaseReference");
        return cle.getKey().intValue();
    }

    public void modifierAvenant(int lotId, SaisieAvenant s) {
        jdbc.sql("""
                        UPDATE lot l JOIN phase p ON p.lotReference = l.lotReference
                        SET l.lotCode = :code, l.lotLibelle = :libelle, l.lotObjet = :objet, l.secteurActiviteeId = :secteur,
                            l.lotDureeExecution = :duree, l.lotMontantHT = :ht, l.tauxTVAId = :tva, l.lotMontantTTC = :ttc,
                            p.phaseCode = CONCAT(:prefixe, :code), p.phaseLibelle = CONCAT(:prefixe, :libelle), p.phaseObjet = CONCAT(:prefixe, :objet),
                            p.phaseMontantHT = :ht, p.tauxTVAId = :tva, p.phaseMontantTTC = :ttc, p.phaseDureeExecution = :duree
                        WHERE l.lotReference = :id AND l.lotType = 'Avenant'""")
                .param("id", lotId).param("prefixe", PREFIXE_PHASE).param("code", s.code()).param("libelle", s.libelle())
                .param("objet", s.objet()).param("secteur", s.secteurId()).param("duree", s.dureeExecution()).param("ht", s.montantHt())
                .param("tva", s.tvaId()).param("ttc", s.montantTtc()).update();
    }

    public void supprimerAvenant(int lotId) {
        jdbc.sql("DELETE p FROM phase p JOIN lot l ON l.lotReference = p.lotReference WHERE l.lotReference = :id AND l.lotType = 'Avenant'")
                .param("id", lotId).update();
        jdbc.sql("DELETE FROM lot WHERE lotReference = :id AND lotType = 'Avenant'").param("id", lotId).update();
    }
}
