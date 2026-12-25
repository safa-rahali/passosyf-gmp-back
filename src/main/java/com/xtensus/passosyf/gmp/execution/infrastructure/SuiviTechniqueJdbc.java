package com.xtensus.passosyf.gmp.execution.infrastructure;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviExecution.PhaseMarche;
import com.xtensus.passosyf.gmp.execution.domain.FicheSuivi;
import com.xtensus.passosyf.gmp.execution.domain.OrdreService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Tables héritées {@code ordreservice}, {@code fichesuivitechnique} et {@code pv}. */
@Repository
@RequiredArgsConstructor
public class SuiviTechniqueJdbc {

    /** Identifiant du type « validation de phase », écrit dans l'ancien code. */
    private static final int PV_VALIDATION_PHASE = 2;

    private final JdbcClient jdbc;

    public List<OrdreService> ordres(List<Integer> phases) {
        return phases.isEmpty() ? List.of() : jdbc.sql("""
                        SELECT ordreServiceReference AS id, phaseReference AS phaseId, ordreServiceType AS type, ordreServiceLibelle AS libelle,
                               DATE(ordreServiceDateDebut) AS dateEffet, DATE(ordreServiceDateEdition) AS dateEdition,
                               ordreServiceDureeReelleInterruption AS interruptionJours
                        FROM ordreservice WHERE phaseReference IN (:phases) ORDER BY ordreServiceReference""")
                .param("phases", phases).query(OrdreService.class).list();
    }

    public List<FicheSuivi> fiches(List<Integer> phases) {
        return phases.isEmpty() ? List.of() : jdbc.sql("""
                        SELECT f.ficheSuiviTechniqueReference AS id, f.phaseReference AS phaseId, f.typeFicheSuiviTechniqueId AS typeId,
                               t.typeFicheSuiviTechniqueLibelle AS type, f.ficheSuiviTechniqueLibelle AS libelle, f.ficheSuiviTechniqueObjet AS objet,
                               DATE(f.ficheSuiviTechniqueDateEdition) AS dateEdition, COALESCE(f.ficheSuiviTechniqueReserve, '') = 'oui' AS reserve
                        FROM fichesuivitechnique f JOIN typefichesuivitechnique t ON t.typeFicheSuiviTechniqueId = f.typeFicheSuiviTechniqueId
                        WHERE f.phaseReference IN (:phases) ORDER BY f.ficheSuiviTechniqueDateEdition, f.ficheSuiviTechniqueReference""")
                .param("phases", phases).query(FicheSuivi.class).list();
    }

    public void creerOrdre(int appelOffresId, PhaseMarche phase, String type, String libelle, LocalDate effet, LocalDate edition,
                           Integer interruption) {
        jdbc.sql("""
                        INSERT INTO ordreservice (appelOffreReference, lotReference, phaseReference, ordreServiceType, ordreServiceLibelle,
                               ordreServiceDateDebut, ordreServiceDateEdition, ordreServiceDureeReelleInterruption)
                        VALUES (:ao, :lot, :phase, :type, :libelle, :effet, :edition, :interruption)""")
                .param("ao", appelOffresId).param("lot", phase.lotId()).param("phase", phase.id()).param("type", type).param("libelle", libelle)
                .param("effet", effet).param("edition", edition).param("interruption", interruption).update();
    }

    public void modifierOrdre(int id, String libelle, LocalDate effet, LocalDate edition) {
        jdbc.sql("""
                        UPDATE ordreservice SET ordreServiceLibelle = :libelle, ordreServiceDateDebut = :effet, ordreServiceDateEdition = :edition
                        WHERE ordreServiceReference = :id""")
                .param("id", id).param("libelle", libelle).param("effet", effet).param("edition", edition).update();
    }

    public void supprimerOrdre(int id) {
        jdbc.sql("DELETE FROM ordreservice WHERE ordreServiceReference = :id").param("id", id).update();
    }

    public void creerFiche(int appelOffresId, PhaseMarche phase, int typeId, String libelle, String objet, LocalDate edition, boolean reserve,
                           LocalDateTime saisie) {
        jdbc.sql("""
                        INSERT INTO fichesuivitechnique (appelOffreReference, lotReference, phaseReference, typeFicheSuiviTechniqueId,
                               ficheSuiviTechniqueLibelle, ficheSuiviTechniqueObjet, ficheSuiviTechniqueDateEdition, ficheSuiviTechniqueReserve,
                               ficheSuiviTechniqueDateInsertion)
                        VALUES (:ao, :lot, :phase, :type, :libelle, :objet, :edition, :reserve, :saisie)""")
                .param("ao", appelOffresId).param("lot", phase.lotId()).param("phase", phase.id()).param("type", typeId).param("libelle", libelle)
                .param("objet", objet).param("edition", edition).param("reserve", ouiNon(reserve)).param("saisie", saisie).update();
    }

    public void modifierFiche(int id, int typeId, String libelle, String objet, LocalDate edition, boolean reserve) {
        jdbc.sql("""
                        UPDATE fichesuivitechnique SET typeFicheSuiviTechniqueId = :type, ficheSuiviTechniqueLibelle = :libelle,
                               ficheSuiviTechniqueObjet = :objet, ficheSuiviTechniqueDateEdition = :edition, ficheSuiviTechniqueReserve = :reserve
                        WHERE ficheSuiviTechniqueReference = :id""")
                .param("id", id).param("type", typeId).param("libelle", libelle).param("objet", objet).param("edition", edition)
                .param("reserve", ouiNon(reserve)).update();
    }

    public void supprimerFiche(int id) {
        jdbc.sql("DELETE FROM fichesuivitechnique WHERE ficheSuiviTechniqueReference = :id").param("id", id).update();
    }

    public void creerPvValidation(int appelOffresId, PhaseMarche phase, LocalDate signature, LocalDateTime saisie, String description) {
        jdbc.sql("""
                        INSERT INTO pv (typePVId, appelOffreReference, lotReference, pvLibelle, pvDateSignature, pvDateInsertion, pvDescription)
                        VALUES (:type, :ao, :lot, :libelle, :signature, :saisie, :description)""")
                .param("type", PV_VALIDATION_PHASE).param("ao", appelOffresId).param("lot", phase.lotId()).param("libelle", "PV_" + phase.code())
                .param("signature", signature).param("saisie", saisie).param("description", description).update();
    }

    private static String ouiNon(boolean valeur) {
        return valeur ? "oui" : "non";
    }
}
