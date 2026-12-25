package com.xtensus.passosyf.gmp.shared.temps;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Heure locale du pays ({@code gmp.fuseau-horaire}, variable {@code GMP_FUSEAU_HORAIRE}) : les dates
 * de la base héritée sont des heures locales, sans fuseau. Tunisie par défaut.
 */
@Component
public class Horloge {

    private final Clock horloge;

    @Autowired
    public Horloge(@Value("${gmp.fuseau-horaire:Africa/Tunis}") String fuseau) {
        this(Clock.system(ZoneId.of(fuseau)));
    }

    public Horloge(Clock horloge) {
        this.horloge = horloge;
    }

    /** À la seconde : les colonnes DATETIME de la base arrondiraient les fractions. */
    public LocalDateTime maintenant() {
        return LocalDateTime.now(horloge).truncatedTo(ChronoUnit.SECONDS);
    }

    public LocalDate aujourdhui() {
        return LocalDate.now(horloge);
    }
}
