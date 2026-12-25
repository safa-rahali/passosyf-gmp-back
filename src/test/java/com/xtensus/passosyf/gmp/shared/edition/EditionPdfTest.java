package com.xtensus.passosyf.gmp.shared.edition;

import static org.assertj.core.api.Assertions.assertThat;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.xtensus.passosyf.gmp.shared.edition.Tableau.Colonne;
import com.xtensus.passosyf.gmp.shared.edition.Tableau.Ligne;
import com.xtensus.passosyf.gmp.shared.temps.Horloge;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class EditionPdfTest {

    private final EditionPdf edition = new EditionPdf(
            () -> new EnTetes.Textes("République Tunisienne", "Ministère d'essai\nTunis", "GMP"),
            new Horloge(Clock.fixed(Instant.parse("2026-12-24T17:00:00Z"), ZoneId.of("Africa/Tunis"))));

    @Test
    void unTableauAvecGroupesEtDonneesHostiles() throws IOException {
        Tableau tableau = new Tableau("Répartition", List.of(Colonne.texte("Niveau", 4),
                Colonne.nombre("Nbre", 1).dans("AOO\" + System.exit(1) + \""), Colonne.nombre("Montant", 2).dans("AOO\" + System.exit(1) + \"")),
                List.of(Ligne.de("${x} $F{forte} <b>Étape</b>", "1", Formats.nombre(new BigDecimal("1234567.5"), 3)),
                        new Ligne(List.of("Total", "1", "2"), true)), "Une note.");
        String texte = texte(new Rapport("essai", "Rapport d'essai", "Plan 2027", true,
                List.of(Tableau.fiche("Fiche").ligne("Objet", "Une école").ligne("Vide", " ").tableau(), tableau)), 1);
        assertThat(texte).contains("République Tunisienne", "Ministère d'essai", "Rapport d'essai", "Plan 2027", "Une école", "Répartition",
                "System.exit(1)", "$F{forte} <b>Étape</b>", "1 234 567,500", "Une note.", "Édité le 24/12/2026 à 18:00").doesNotContain("Vide");
    }

    @Test
    void lesEnTetesSontRepetesSurChaquePage() throws IOException {
        List<Ligne> lignes = IntStream.rangeClosed(1, 120).mapToObj(i -> Ligne.de(String.valueOf(i), "Libellé long ".repeat(12))).toList();
        Rapport rapport = new Rapport("long", "Long", null, false,
                List.of(Tableau.de(null, List.of(Colonne.centree("N°", 1), Colonne.texte("Désignation", 6)), lignes)));
        assertThat(texte(rapport, 3)).contains("Désignation", "Page 3 /");
    }

    @Test
    void lesNombresSuiventLeFormatFrancais() {
        assertThat(Formats.part(1, 3)).isEqualTo("33,3\u00A0%");
        assertThat(Formats.part(1, 1)).isEqualTo("100\u00A0%");
        assertThat(Formats.part(1, 0)).isEmpty();
        assertThat(Formats.nombre(1500)).isEqualTo("1\u00A0500");
    }

    private String texte(Rapport rapport, int page) throws IOException {
        byte[] pdf = edition.produire(rapport);
        try (PdfReader lecteur = new PdfReader(pdf)) {
            return new PdfTextExtractor(lecteur).getTextFromPage(page).replaceAll("[\\s\u00A0]+", " ");
        }
    }
}
