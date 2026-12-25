package com.xtensus.passosyf.gmp.facturation.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Avance accordée sur un lot (table héritée {@code avance}). */
public record Avance(int id, int lotId, String intitule, String description, LocalDate dateDemande, LocalDate dateAccord, int modeReglementId,
                     String modeReglement, int etatId, String etat, BigDecimal pourcentage, BigDecimal montantHt, BigDecimal montantTtc) {
}
