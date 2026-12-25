package com.xtensus.passosyf.gmp.documents;

import com.xtensus.passosyf.gmp.documents.Documents.Depot;
import com.xtensus.passosyf.gmp.documents.Documents.Fichier;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

/** Formes HTTP communes aux modules qui joignent des documents. */
public final class EchangeFichier {

    private EchangeFichier() {
    }

    public static Depot depot(String nom, String objet, String commentaire, MultipartFile fichier) {
        try {
            return new Depot(nom, objet, commentaire, fichier.getOriginalFilename(), fichier.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Toujours en pièce jointe : un fichier déposé n'est jamais exécuté dans la page. */
    public static ResponseEntity<byte[]> reponse(Fichier fichier) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fichier.typeMime()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(fichier.nom(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(fichier.contenu());
    }
}
