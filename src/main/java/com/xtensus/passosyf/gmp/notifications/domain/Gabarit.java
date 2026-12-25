package com.xtensus.passosyf.gmp.notifications.domain;

import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.web.util.HtmlUtils;

/** Remplacement des repères d'un modèle. Un repère inconnu reste tel quel ; une couleur {@code #eeeeee} n'en est pas un. */
public final class Gabarit {

    private static final Pattern REPERE = Pattern.compile("#[a-zI](?![A-Za-z0-9])");

    private Gabarit() {
    }

    /** Message HTML : les valeurs sont échappées. */
    public static String html(String modele, Map<String, String> valeurs) {
        return remplacer(modele, valeurs, valeur -> HtmlUtils.htmlEscape(valeur, "UTF-8"));
    }

    /** Objet, sur une seule ligne. */
    public static String objet(String modele, Map<String, String> valeurs) {
        return remplacer(modele, valeurs, UnaryOperator.identity()).replaceAll("\\s+", " ").strip();
    }

    private static String remplacer(String modele, Map<String, String> valeurs, UnaryOperator<String> forme) {
        Map<String, String> parCode = valeurs.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> forme.apply(e.getValue())));
        return REPERE.matcher(modele).replaceAll(r -> Matcher.quoteReplacement(parCode.getOrDefault(r.group(), r.group())));
    }
}
