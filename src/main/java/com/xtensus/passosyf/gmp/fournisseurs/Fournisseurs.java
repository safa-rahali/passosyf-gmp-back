package com.xtensus.passosyf.gmp.fournisseurs;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/** Fournisseurs vus des autres modules. */
public interface Fournisseurs {

    /** @param exclu en liste rouge aujourd'hui */
    record Resume(int id, String raisonSociale, String email, boolean compteActif, boolean exclu) {
    }

    int nombre();

    boolean existe(int id);

    List<Resume> resumes(Collection<Integer> ids);

    /** Fournisseurs déclarés pour un type de marché. */
    List<Resume> parTypeMarche(int typeMarcheId);

    /** Vrai pendant une période de liste rouge, bornes comprises ; sans date de fin, l'exclusion dure (Q9). */
    boolean exclu(int id, LocalDate date);
}
