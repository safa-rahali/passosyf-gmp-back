package com.xtensus.passosyf.gmp.execution.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Durée réelle d'une phase, de son démarrage à sa finalisation. */
public final class Duree {

    private Duree() {
    }

    public static int brute(LocalDate demarrage, LocalDate finalisation) {
        return (int) ChronoUnit.DAYS.between(demarrage, finalisation);
    }

    /** Il reste au moins un jour d'exécution, comme dans l'ancien écran de validation. */
    public static int interruptionMaximale(LocalDate demarrage, LocalDate finalisation) {
        return Math.max(0, brute(demarrage, finalisation) - 1);
    }

    /** Durée prévue moins durée réelle : négatif en cas de retard. */
    public static int ecart(int prevue, LocalDate demarrage, LocalDate finalisation, int interruption) {
        return prevue - (brute(demarrage, finalisation) - interruption);
    }
}
