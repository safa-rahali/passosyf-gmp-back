package com.xtensus.passosyf.gmp.execution;

import java.math.BigDecimal;

/** Port : cautions qui conditionnent le début d'une phase, tenues par le module Facturation. */
public interface CautionsDefinitives {

    /** Total des cautions définitives du contrat, sans celles des avances et des avenants. */
    BigDecimal total(int marcheId);
}
