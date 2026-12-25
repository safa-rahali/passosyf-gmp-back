package com.xtensus.passosyf.gmp.shared.edition;

import java.text.Normalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

/** Réponse HTTP d'un rapport ou d'une lettre en PDF. */
@Component
@RequiredArgsConstructor
public class Pdf {

    private final EditionPdf edition;

    public ResponseEntity<byte[]> repondre(Rapport rapport) {
        return repondre(rapport.fichier(), edition.produire(rapport));
    }

    public ResponseEntity<byte[]> repondre(Lettre lettre) {
        return repondre(lettre.reference(), edition.produire(lettre));
    }

    private static ResponseEntity<byte[]> repondre(String fichier, byte[] contenu) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(nom(fichier) + ".pdf").build().toString())
                .body(contenu);
    }

    /** Lettres sans accent, chiffres et tirets. */
    private static String nom(String texte) {
        return Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replaceAll("[^A-Za-z0-9_-]+", "-");
    }
}
