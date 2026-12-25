package com.xtensus.passosyf.gmp.appelsoffres.domain;

import java.math.BigDecimal;

public record Phase(int id, int lotId, Integer numero, String code, String libelle, String objet, BigDecimal montantHt,
                    int tvaId, BigDecimal montantTtc, String etat) {
}
