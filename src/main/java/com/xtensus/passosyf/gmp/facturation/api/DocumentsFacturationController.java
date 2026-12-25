package com.xtensus.passosyf.gmp.facturation.api;

import com.xtensus.passosyf.gmp.facturation.application.PiecesFacturation;
import com.xtensus.passosyf.gmp.documents.Documents;
import com.xtensus.passosyf.gmp.documents.Documents.DocumentJoint;
import com.xtensus.passosyf.gmp.documents.EchangeFichier;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Documents d'une caution, d'une avance ou d'une facture. */
@RestController
@RequestMapping("/api/v1/facturation/{marcheId}/{genre:cautions|avances|factures}/{id}/documents")
@LectureFacturation
@RequiredArgsConstructor
class DocumentsFacturationController {

    private final PiecesFacturation pieces;
    private final Documents documents;

    record Ordre(@NotNull List<@NotNull Integer> documents) {
    }

    @GetMapping
    List<DocumentJoint> lister(@PathVariable int marcheId, @PathVariable String genre, @PathVariable int id) {
        return documents.lister(rattachement(marcheId, genre, id));
    }

    @EcritureFacturation
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    void deposer(@PathVariable int marcheId, @PathVariable String genre, @PathVariable int id, @RequestParam @NotBlank @Size(max = 100) String nom,
                 @RequestParam(required = false) @Size(max = 100) String objet,
                 @RequestParam(required = false) @Size(max = 1000) String commentaire, @RequestParam MultipartFile fichier) {
        documents.deposer(rattachement(marcheId, genre, id), EchangeFichier.depot(nom, objet, commentaire, fichier));
    }

    @GetMapping("/{documentId}/fichier")
    ResponseEntity<byte[]> telecharger(@PathVariable int marcheId, @PathVariable String genre, @PathVariable int id, @PathVariable int documentId) {
        return EchangeFichier.reponse(documents.lire(rattachement(marcheId, genre, id), documentId));
    }

    @EcritureFacturation
    @PutMapping("/ordre")
    void ordonner(@PathVariable int marcheId, @PathVariable String genre, @PathVariable int id, @Valid @RequestBody Ordre ordre) {
        documents.ordonner(rattachement(marcheId, genre, id), ordre.documents());
    }

    @EcritureFacturation
    @DeleteMapping("/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void retirer(@PathVariable int marcheId, @PathVariable String genre, @PathVariable int id, @PathVariable int documentId) {
        documents.retirer(rattachement(marcheId, genre, id), documentId);
    }

    private Rattachement rattachement(int marcheId, String genre, int id) {
        return pieces.rattachement(marcheId, switch (genre) {
            case "cautions" -> Rattachement.Type.CAUTION;
            case "avances" -> Rattachement.Type.AVANCE;
            default -> Rattachement.Type.FACTURE;
        }, id);
    }
}
