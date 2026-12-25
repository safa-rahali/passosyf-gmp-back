/** E-mails aux fournisseurs : modèles, file d'envoi et historique. */
@ApplicationModule(displayName = "Notifications",
        allowedDependencies = {"shared", "parametrage", "fournisseurs", "appelsoffres", "echanges", "contrats", "lettres"})
package com.xtensus.passosyf.gmp.notifications;

import org.springframework.modulith.ApplicationModule;
