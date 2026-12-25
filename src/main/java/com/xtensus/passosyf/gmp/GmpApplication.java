package com.xtensus.passosyf.gmp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * PASSOSYF GMP : appels d'offres, dépouillement, contrats et exécution des marchés.
 * <p>
 * Monolithe modulaire : chaque sous-package direct est un module Spring Modulith.
 */
@SpringBootApplication
public class GmpApplication {

    public static void main(String[] args) {
        SpringApplication.run(GmpApplication.class, args);
    }
}
