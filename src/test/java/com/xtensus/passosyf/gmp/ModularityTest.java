package com.xtensus.passosyf.gmp;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Vérifie les frontières du monolithe modulaire : pas de cycle, pas d'accès aux packages internes
 * d'un autre module, dépendances autorisées ({@code allowedDependencies}) respectées.
 */
class ModularityTest {

    private final ApplicationModules modules = ApplicationModules.of(GmpApplication.class);

    @Test
    void lesModulesRespectentLeursFrontieres() {
        modules.verify();
    }
}
