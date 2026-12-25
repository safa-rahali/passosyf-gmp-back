package com.xtensus.passosyf.gmp.fournisseurs.domain;

import java.time.LocalDate;

/** Inscription d'un fournisseur en liste rouge. */
public record Exclusion(int id, Integer motifId, LocalDate debut, LocalDate fin, String decision) {
}
