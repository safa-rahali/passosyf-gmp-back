package com.xtensus.passosyf.gmp.appelsoffres;

import java.util.stream.Stream;

/** États principaux hérités ({@code etat_principale}), écrits par identifiant dans l'ancien code. */
public enum EtapeDepouillement {

    AVANT(1), ADMINISTRATIF(2), FINANCIER(3), TECHNIQUE(4), TERMINE(5);

    private final int id;

    EtapeDepouillement(int id) {
        this.id = id;
    }

    public int id() {
        return id;
    }

    public static EtapeDepouillement de(int id) {
        return Stream.of(values()).filter(e -> e.id == id).findFirst().orElse(AVANT);
    }
}
