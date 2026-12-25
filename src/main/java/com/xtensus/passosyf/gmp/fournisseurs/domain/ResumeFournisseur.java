package com.xtensus.passosyf.gmp.fournisseurs.domain;

/** Ligne de la liste des fournisseurs. */
public record ResumeFournisseur(int id, String raisonSociale, String matriculeFiscal, String ville, String telephone,
                                String email, boolean compteActif, boolean exclu) {
}
