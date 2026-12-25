package com.xtensus.passosyf.gmp.appelsoffres.domain;

import java.math.BigDecimal;

/** Valeur propre à un appel d'offres, copiée du modèle à sa création. */
public record ParametreAppelOffres(int id, String libelle, BigDecimal valeur, String symbole, String contenu, Integer ordre) {
}
