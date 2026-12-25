package com.xtensus.passosyf.gmp.facturation;

import java.math.BigDecimal;
import java.util.List;

/** Sommes déjà engagées sur les lots d'un contrat, pour son décompte. L'appelant contrôle l'accès au contrat. */
public interface Reglements {

    /**
     * @param avancesTtc  avances accordées ; une demande n'est pas comptée
     * @param facturesTtc factures, acomptes déduits
     */
    record ReglementsLot(int lotId, BigDecimal avancesTtc, BigDecimal acomptesTtc, BigDecimal facturesTtc) {
    }

    List<ReglementsLot> lire(List<Integer> lots);
}
