package com.xtensus.passosyf.gmp.cloture.domain;

import java.time.LocalDate;

/** Passage de l'intervenant pour une intervention. */
public record FicheIntervention(int id, int interventionId, LocalDate date, String intervenant, String commentaire) {
}
