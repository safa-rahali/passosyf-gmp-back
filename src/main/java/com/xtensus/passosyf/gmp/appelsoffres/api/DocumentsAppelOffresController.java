package com.xtensus.passosyf.gmp.appelsoffres.api;

import com.xtensus.passosyf.gmp.appelsoffres.AppelsOffres;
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

/** Documents d'un appel d'offres. */
@RestController
@RequestMapping("/api/v1/appels-offres/{aoId}/documents")
@RequiredArgsConstructor
class DocumentsAppelOffresController {

    private final AppelsOffres appelsOffres;
    private final Documents documents;

    record Ordre(@NotNull List<@NotNull Integer> documents) {
    }

    @GetMapping
    List<DocumentJoint> lister(@PathVariable int aoId) {
        return documents.lister(rattachement(aoId));
    }

    @EcritureAppelsOffres
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    void deposer(@PathVariable int aoId, @RequestParam @NotBlank @Size(max = 100) String nom,
                 @RequestParam(required = false) @Size(max = 100) String objet,
                 @RequestParam(required = false) @Size(max = 1000) String commentaire, @RequestParam MultipartFile fichier) {
        documents.deposer(rattachement(aoId), EchangeFichier.depot(nom, objet, commentaire, fichier));
    }

    @GetMapping("/{documentId}/fichier")
    ResponseEntity<byte[]> telecharger(@PathVariable int aoId, @PathVariable int documentId) {
        return EchangeFichier.reponse(documents.lire(rattachement(aoId), documentId));
    }

    @EcritureAppelsOffres
    @PutMapping("/ordre")
    void ordonner(@PathVariable int aoId, @Valid @RequestBody Ordre ordre) {
        documents.ordonner(rattachement(aoId), ordre.documents());
    }

    @EcritureAppelsOffres
    @DeleteMapping("/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void retirer(@PathVariable int aoId, @PathVariable int documentId) {
        documents.retirer(rattachement(aoId), documentId);
    }

    private Rattachement rattachement(int aoId) {
        appelsOffres.exigerAccessible(aoId);
        return new Rattachement(Rattachement.Type.APPEL_OFFRES, aoId);
    }
}
