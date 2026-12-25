package com.xtensus.passosyf.gmp.cloture.domain;

import java.time.LocalDate;

/**
 * Procès-verbal d'un lot (table {@code pv}) ou du contrat ({@code pvmarche}).
 *
 * @param lotId vide pour le contrat
 */
public record ProcesVerbal(int id, Integer lotId, int typeId, String type, String libelle, LocalDate date, String description) {

    /** Identifiants des types, écrits dans l'ancien code. */
    public static final int LOT_PROVISOIRE = 3;
    public static final int LOT_DEFINITIF = 4;
    public static final int MARCHE_PROVISOIRE = 6;
    public static final int MARCHE_DEFINITIF = 7;
    public static final int MARCHE_CLOTURE = 8;
}
