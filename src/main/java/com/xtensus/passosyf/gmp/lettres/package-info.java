/** Lettres aux fournisseurs : acceptation d'une offre, relance pour pièces manquantes. */
@ApplicationModule(displayName = "Lettres",
        allowedDependencies = {"shared", "parametrage", "fournisseurs", "appelsoffres", "depouillement", "contrats"})
package com.xtensus.passosyf.gmp.lettres;

import org.springframework.modulith.ApplicationModule;
