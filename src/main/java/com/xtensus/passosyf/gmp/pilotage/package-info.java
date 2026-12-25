/** Tableau de bord : lecture seule, sans table propre. */
@ApplicationModule(displayName = "Pilotage",
        allowedDependencies = {"shared", "fournisseurs", "commissions", "appelsoffres", "depouillement", "contrats"})
package com.xtensus.passosyf.gmp.pilotage;

import org.springframework.modulith.ApplicationModule;
