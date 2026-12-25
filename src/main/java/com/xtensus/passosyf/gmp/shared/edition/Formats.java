package com.xtensus.passosyf.gmp.shared.edition;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Mise en forme française des valeurs d'un rapport ; une valeur absente donne un texte vide. */
public final class Formats {

    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** Espace insécable : un montant ne se coupe pas en fin de ligne. */
    private static final char ESPACE = '\u00A0';
    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    private Formats() {
    }

    public static String date(LocalDate date) {
        return date == null ? "" : JOUR.format(date);
    }

    public static String nombre(Integer nombre) {
        return nombre == null ? "" : nombre(BigDecimal.valueOf(nombre), 0);
    }

    public static String nombre(BigDecimal valeur, int decimales) {
        return valeur == null ? "" : format(decimales == 0 ? "#,##0" : "#,##0." + "0".repeat(decimales)).format(valeur);
    }

    /** Part de {@code valeur} dans {@code total}, une décimale au plus ; vide si le total est nul. */
    public static String part(BigDecimal valeur, BigDecimal total) {
        return total.signum() == 0 ? "" : format("#,##0.#").format(valeur.multiply(CENT).divide(total, 1, RoundingMode.HALF_UP)) + ESPACE + "%";
    }

    public static String part(int valeur, int total) {
        return part(BigDecimal.valueOf(valeur), BigDecimal.valueOf(total));
    }

    /** Montant au millime. */
    public static String montant(BigDecimal valeur) {
        return nombre(valeur, 3);
    }

    private static DecimalFormat format(String motif) {
        DecimalFormatSymbols symboles = DecimalFormatSymbols.getInstance(Locale.FRANCE);
        symboles.setGroupingSeparator(ESPACE);
        DecimalFormat format = new DecimalFormat(motif, symboles);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format;
    }
}
