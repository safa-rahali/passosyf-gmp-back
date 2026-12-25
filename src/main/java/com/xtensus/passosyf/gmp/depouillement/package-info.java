/** Dépouillement : pièces administratives, notes techniques, offres financières et attribution des lots. */
@ApplicationModule(displayName = "Dépouillement",
        allowedDependencies = {"shared", "parametrage", "fournisseurs", "commissions", "appelsoffres"})
package com.xtensus.passosyf.gmp.depouillement;

import org.springframework.modulith.ApplicationModule;
