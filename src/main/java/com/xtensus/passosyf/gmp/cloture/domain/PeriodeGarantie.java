package com.xtensus.passosyf.gmp.cloture.domain;

import java.time.LocalDate;

/** Garantie ouverte par la réception provisoire d'un lot (table héritée {@code periodegrantie}). */
public record PeriodeGarantie(int id, int lotId, LocalDate debut, Integer dureeJours) {

    /** Vide si la durée est inconnue. */
    public LocalDate fin() {
        return debut == null || dureeJours == null ? null : debut.plusDays(dureeJours);
    }
}
