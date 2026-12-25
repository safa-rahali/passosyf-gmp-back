/**
 * Appels d'offres : AO, lots, phases, cahiers des charges, publication, fournisseurs invités.
 *
 * <p>Le propriétaire des AO entre les modules PASSOSYF reste à décider : les autres modules de GMP ne
 * passent que par {@link com.xtensus.passosyf.gmp.appelsoffres.AppelsOffres} et les événements de ce
 * paquet, pour pouvoir remplacer ce module par un appel à un autre service.
 */
@ApplicationModule(displayName = "Appels d'offres",
        allowedDependencies = {"shared", "parametrage", "fournisseurs", "commissions", "documents"})
package com.xtensus.passosyf.gmp.appelsoffres;

import org.springframework.modulith.ApplicationModule;
