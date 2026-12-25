package com.xtensus.passosyf.gmp.execution.domain;

import java.time.LocalDate;

/** Fiche de suivi technique d'une phase (table héritée {@code fichesuivitechnique}). */
public record FicheSuivi(int id, int phaseId, int typeId, String type, String libelle, String objet, LocalDate dateEdition, boolean reserve) {
}
