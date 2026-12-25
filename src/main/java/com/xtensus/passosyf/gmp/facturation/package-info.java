/** Facturation des contrats : cautions définitives, avances, acomptes et factures. */
@ApplicationModule(displayName = "Facturation",
        allowedDependencies = {"shared", "parametrage", "appelsoffres", "contrats", "execution", "documents"})
package com.xtensus.passosyf.gmp.facturation;

import org.springframework.modulith.ApplicationModule;
