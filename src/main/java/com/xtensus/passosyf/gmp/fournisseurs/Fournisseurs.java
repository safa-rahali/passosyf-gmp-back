package com.xtensus.passosyf.gmp.fournisseurs;

import java.time.LocalDate;

/** Fournisseurs vus des autres modules. */
public interface Fournisseurs {

    boolean existe(int id);

    /** Vrai pendant une période de liste rouge, bornes comprises ; sans date de fin, l'exclusion dure (Q9). */
    boolean exclu(int id, LocalDate date);
}
