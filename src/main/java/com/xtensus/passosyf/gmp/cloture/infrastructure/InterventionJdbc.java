package com.xtensus.passosyf.gmp.cloture.infrastructure;

import com.xtensus.passosyf.gmp.cloture.domain.FicheIntervention;
import com.xtensus.passosyf.gmp.cloture.domain.Intervention;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Tables héritées {@code intervention} et {@code ficheintervention}. */
@Repository
@RequiredArgsConstructor
public class InterventionJdbc {

    private final JdbcClient jdbc;

    public List<Intervention> lister(List<Integer> lots) {
        return lots.isEmpty() ? List.of() : jdbc.sql("""
                        SELECT i.interventionId AS id, g.lotId, i.interventionLibelle AS libelle, i.interventionObjet AS objet,
                               i.interventionDateDemande AS dateDemande, i.interventionDemandeur AS demandeur, i.typeInterventionId AS typeId,
                               t.typeInterventionLibelle AS type, i.prioriteId, p.prioritelibelle AS priorite, i.statusid AS statutId,
                               s.statusLibelle AS statut
                        FROM intervention i JOIN periodegrantie g ON g.periodeGrantieId = i.periodeGrantieId
                        JOIN priorite p ON p.prioriteId = i.prioriteId JOIN status s ON s.statusId = i.statusid
                        LEFT JOIN typeintervention t ON t.typeInterventionId = i.typeInterventionId
                        WHERE g.lotId IN (:lots) ORDER BY i.interventionDateDemande, i.interventionId""")
                .param("lots", lots).query(Intervention.class).list();
    }

    public void creer(int periodeId, Intervention i, LocalDateTime saisie) {
        jdbc.sql("""
                        INSERT INTO intervention (periodeGrantieId, interventionLibelle, interventionObjet, interventionDateDemande,
                               interventionDateDerniereMiseAJour, interventionDemandeur, typeInterventionId, prioriteId, statusid)
                        VALUES (:periode, :libelle, :objet, :demande, :saisie, :demandeur, :type, :priorite, :statut)""")
                .param("periode", periodeId).param("libelle", i.libelle()).param("objet", i.objet()).param("demande", i.dateDemande())
                .param("saisie", saisie).param("demandeur", i.demandeur()).param("type", i.typeId()).param("priorite", i.prioriteId())
                .param("statut", i.statutId()).update();
    }

    public void modifier(Intervention i, LocalDateTime saisie) {
        jdbc.sql("""
                        UPDATE intervention SET interventionLibelle = :libelle, interventionObjet = :objet, interventionDateDemande = :demande,
                               interventionDateDerniereMiseAJour = :saisie, typeInterventionId = :type, prioriteId = :priorite, statusid = :statut
                        WHERE interventionId = :id""")
                .param("id", i.id()).param("libelle", i.libelle()).param("objet", i.objet()).param("demande", i.dateDemande())
                .param("saisie", saisie).param("type", i.typeId()).param("priorite", i.prioriteId()).param("statut", i.statutId()).update();
    }

    public void supprimer(int id) {
        jdbc.sql("DELETE FROM intervention WHERE interventionId = :id").param("id", id).update();
    }

    public List<FicheIntervention> fiches(List<Integer> interventions) {
        return interventions.isEmpty() ? List.of() : jdbc.sql("""
                        SELECT ficheInterventionId AS id, interventionId, DATE(ficheInterventionDateIntervention) AS date,
                               ficheInterventionIntervenant AS intervenant, ficheInterventionCommentaire AS commentaire
                        FROM ficheintervention WHERE interventionId IN (:interventions)
                        ORDER BY ficheInterventionDateIntervention, ficheInterventionId""")
                .param("interventions", interventions).query(FicheIntervention.class).list();
    }

    public void creerFiche(FicheIntervention f, LocalDateTime saisie) {
        jdbc.sql("""
                        INSERT INTO ficheintervention (interventionId, ficheInterventionDateIntervention, ficheInterventionIntervenant,
                               ficheInterventionCommentaire, ficheInterventionDateInsertion, ficheInterventionDateDerniereMiseAJour)
                        VALUES (:intervention, :date, :intervenant, :commentaire, :saisie, :saisie)""")
                .param("intervention", f.interventionId()).param("date", f.date()).param("intervenant", f.intervenant())
                .param("commentaire", f.commentaire()).param("saisie", saisie).update();
    }

    public void modifierFiche(FicheIntervention f, LocalDateTime saisie) {
        jdbc.sql("""
                        UPDATE ficheintervention SET ficheInterventionDateIntervention = :date, ficheInterventionIntervenant = :intervenant,
                               ficheInterventionCommentaire = :commentaire, ficheInterventionDateDerniereMiseAJour = :saisie
                        WHERE ficheInterventionId = :id""")
                .param("id", f.id()).param("date", f.date()).param("intervenant", f.intervenant()).param("commentaire", f.commentaire())
                .param("saisie", saisie).update();
    }

    public void supprimerFiche(int id) {
        jdbc.sql("DELETE FROM ficheintervention WHERE ficheInterventionId = :id").param("id", id).update();
    }
}
