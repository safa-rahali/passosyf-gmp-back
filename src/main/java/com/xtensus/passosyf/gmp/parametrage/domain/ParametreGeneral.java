package com.xtensus.passosyf.gmp.parametrage.domain;

import java.math.BigDecimal;

/** Paramètre hérité : une valeur numérique, un symbole et un contenu texte. Les règles le lisent par son libellé. */
public record ParametreGeneral(int id, String libelle, BigDecimal valeur, String symbole, String contenu, Integer ordre) {
}
