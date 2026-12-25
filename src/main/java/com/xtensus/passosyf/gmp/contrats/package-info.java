/** Contrats conclus sur les lots attribués : création, correction, résiliation, annonce de l'attribution. */
@ApplicationModule(displayName = "Contrats",
        allowedDependencies = {"shared", "parametrage", "fournisseurs", "appelsoffres", "depouillement", "documents"})
package com.xtensus.passosyf.gmp.contrats;

import org.springframework.modulith.ApplicationModule;
