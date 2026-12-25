package com.xtensus.passosyf.gmp.appelsoffres.application;

import com.xtensus.passosyf.gmp.appelsoffres.domain.DossierPpm;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Port vers les dossiers de PPM (Q6). L'ancienne application lisait les tables de PPM en SQL ; ici,
 * seul l'adaptateur sait d'où ils viennent.
 */
public interface DossiersPpm {

    /** Dernière version de chaque dossier à cet état, à partir de cette date (Q7). */
    List<DossierPpm> valides(int etatId, LocalDate dateMinimale);

    Optional<DossierPpm> trouver(int id);
}
