package com.xtensus.passosyf.gmp.appelsoffres;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Ce que l'exécution d'un contrat lit et modifie sur ses lots, ses phases et ses avenants. */
public interface SuiviExecution {

    /** Rangs de l'état, communs aux lots et aux phases. */
    int CREE = 1;
    int EN_COURS = 2;
    int FINALISE = 3;
    int VALIDE = 4;
    /** Lots seulement. */
    int RECEPTION_PROVISOIRE = 5;
    int RECEPTION_DEFINITIVE = 6;

    /** @param avenant l'ancienne application range un avenant parmi les lots du contrat */
    record LotMarche(int id, Integer numero, String code, String libelle, String objet, boolean avenant, int secteurId, int tvaId,
                     Integer dureeExecution, int etatOrdre, String etat) {
    }

    /**
     * @param dureePrevue durée d'exécution prévue, en jours
     * @param ecartJours  durée prévue moins durée réelle, noté à la validation : négatif en cas de retard
     */
    record PhaseMarche(int id, int lotId, Integer numero, String code, String libelle, int etatOrdre, String etat, BigDecimal montantHt,
                       BigDecimal montantTtc, Integer dureePrevue, BigDecimal avancement, LocalDate dateDemarrage, LocalDate dateFinalisation,
                       LocalDate dateValidation, Integer ecartJours) {
    }

    /** @param garantieJours période de garantie prévue au contrat ; vide pour un avenant */
    record ReceptionLot(int lotId, LocalDate provisoire, LocalDate definitive, Integer garantieJours) {
    }

    record SaisieAvenant(String code, String libelle, String objet, int secteurId, int tvaId, Integer dureeExecution, BigDecimal montantHt,
                         BigDecimal montantTtc) {
    }

    record AvenantCree(int lotId, int phaseId) {
    }

    List<LotMarche> lots(int marcheId);

    List<PhaseMarche> phases(int marcheId);

    List<ReceptionLot> receptions(int marcheId);

    /** Paramètre propre à l'appel d'offres, par exemple {@code marche_avenant_pourcentage}. */
    Optional<BigDecimal> parametre(int appelOffresId, String libelle);

    boolean codeLotUtilise(String code, int saufLotId);

    /** @param date vide quand l'ordre de service de début est supprimé */
    void demarrer(int phaseId, LocalDate date);

    void suivre(int phaseId, BigDecimal avancement, Integer dureePrevue);

    void finaliser(int phaseId, LocalDate date);

    void valider(int phaseId, LocalDate date, int ecartJours);

    /** @param pourcentage total des acomptes facturés sur la phase */
    void noterAcomptes(int phaseId, BigDecimal pourcentage);

    void changerEtatPhase(int phaseId, int etatOrdre);

    void changerEtatLot(int lotId, int etatOrdre);

    /** @param ecartJours total des jours de retard du lot, négatif comme l'écart d'une phase */
    void receptionnerProvisoirement(int lotId, LocalDate date, int ecartJours);

    void receptionnerDefinitivement(int lotId, LocalDate date);

    AvenantCree creerAvenant(int appelOffresId, int marcheId, int numero, SaisieAvenant saisie);

    void modifierAvenant(int lotId, SaisieAvenant saisie);

    void supprimerAvenant(int lotId);
}
