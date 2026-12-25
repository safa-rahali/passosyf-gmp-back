/** Réceptions, garantie, interventions, décompte et clôture des contrats. */
@ApplicationModule(displayName = "Réceptions et clôture",
        allowedDependencies = {"shared", "parametrage", "appelsoffres", "contrats", "execution", "facturation", "documents"})
package com.xtensus.passosyf.gmp.cloture;

import org.springframework.modulith.ApplicationModule;
