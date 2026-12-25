package com.xtensus.passosyf.gmp.appelsoffres.domain;

import java.math.BigDecimal;

public record Lot(int id, int appelOffresId, Integer numero, String code, String libelle, String objet, int secteurId,
                  int nombrePhases, Integer dureeExecution, BigDecimal montantHt, int tvaId, BigDecimal montantTtc,
                  BigDecimal noteTechnique, String etat, int phasesSaisies) {
}
