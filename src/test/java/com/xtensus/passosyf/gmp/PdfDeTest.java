package com.xtensus.passosyf.gmp;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.io.IOException;

/** Texte des PDF produits par l'API. */
public final class PdfDeTest {

    private PdfDeTest() {
    }

    public static String texte(byte[] pdf) throws IOException {
        try (PdfReader lecteur = new PdfReader(pdf)) {
            StringBuilder texte = new StringBuilder();
            for (int page = 1; page <= lecteur.getNumberOfPages(); page++) {
                texte.append(new PdfTextExtractor(lecteur).getTextFromPage(page)).append(' ');
            }
            return texte.toString().replaceAll("[\\s\u00A0]+", " ");
        }
    }
}
