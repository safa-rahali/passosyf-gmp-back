package com.xtensus.passosyf.gmp.depouillement.domain;

import com.xtensus.passosyf.gmp.appelsoffres.EtapeDepouillement;

/** Ordre des évaluations après l'examen administratif, choisi à l'ouverture des plis (Q11). */
public enum Ordre {

    /** Seules les offres techniquement retenues sont chiffrées. */
    ATF(EtapeDepouillement.TECHNIQUE, EtapeDepouillement.FINANCIER),
    /** Les offres sont notées de la moins chère à la plus chère, jusqu'à la première retenue. */
    AFT(EtapeDepouillement.FINANCIER, EtapeDepouillement.TECHNIQUE);

    private final EtapeDepouillement deuxieme;
    private final EtapeDepouillement derniere;

    Ordre(EtapeDepouillement deuxieme, EtapeDepouillement derniere) {
        this.deuxieme = deuxieme;
        this.derniere = derniere;
    }

    public EtapeDepouillement deuxieme() {
        return deuxieme;
    }

    public EtapeDepouillement derniere() {
        return derniere;
    }
}
