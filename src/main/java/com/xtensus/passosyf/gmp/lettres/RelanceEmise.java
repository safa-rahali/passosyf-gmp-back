package com.xtensus.passosyf.gmp.lettres;

import java.util.List;

/** Une lettre de relance est établie. */
public record RelanceEmise(int lettreId, int appelOffresId, int fournisseurId, List<String> pieces, int delaiHeures) {
}
