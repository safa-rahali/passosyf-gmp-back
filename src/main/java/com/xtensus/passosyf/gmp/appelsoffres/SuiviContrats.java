package com.xtensus.passosyf.gmp.appelsoffres;

import java.math.BigDecimal;
import java.util.List;

/** Ce que les contrats lisent et modifient sur un appel d'offres dépouillé, ses lots et ses phases. */
public interface SuiviContrats {

    /** @param marcheId vide tant que le lot n'a pas de contrat */
    record LotDepouille(int id, String code, String libelle, Integer marcheId, Integer garantieJours) {
    }

    /** @param tvaId taux de l'offre, qui remplace celui de l'estimation */
    record MontantPhase(int phaseId, int tvaId, BigDecimal montantHt, BigDecimal montantTtc) {
    }

    /** Appels d'offres dépouillés du périmètre de l'utilisateur connecté, contrats à conclure. */
    List<AppelsOffres.Resume> depouilles();

    List<LotDepouille> lots(int appelOffresId);

    /** Fait attendre les autres écritures sur cet appel d'offres jusqu'à la fin de la transaction. */
    void verrouiller(int appelOffresId);

    void rattacher(int lotId, int marcheId, int garantieJours, List<MontantPhase> montants);

    void changerGarantie(int lotId, int garantieJours);

    /** Les lots d'un contrat supprimé peuvent recevoir un nouveau contrat. */
    void detacher(int appelOffresId, int marcheId);

    /** Tous les lots attribués ont un contrat. */
    void conclure(int appelOffresId);
}
