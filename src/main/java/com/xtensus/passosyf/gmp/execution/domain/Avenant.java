package com.xtensus.passosyf.gmp.execution.domain;

import java.math.BigDecimal;

/** Données exactes d'un avenant ; son libellé et son état sont ceux de son lot. */
public record Avenant(int lotId, int phaseId, int numero, BigDecimal pourcentage, BigDecimal montantHt, BigDecimal montantTtc) {
}
