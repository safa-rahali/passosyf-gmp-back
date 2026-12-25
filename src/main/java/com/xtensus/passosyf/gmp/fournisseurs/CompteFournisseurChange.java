package com.xtensus.passosyf.gmp.fournisseurs;

/** Le compte d'un fournisseur vient d'être activé ou désactivé : il est à prévenir. */
public record CompteFournisseurChange(int fournisseurId, boolean actif) {
}
