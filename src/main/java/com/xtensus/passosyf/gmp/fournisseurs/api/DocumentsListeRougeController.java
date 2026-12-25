package com.xtensus.passosyf.gmp.fournisseurs.api;

import com.xtensus.passosyf.gmp.documents.Documents;
import com.xtensus.passosyf.gmp.documents.Documents.DocumentJoint;
import com.xtensus.passosyf.gmp.documents.EchangeFichier;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import com.xtensus.passosyf.gmp.fournisseurs.application.FournisseurService;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Décisions jointes à une inscription en liste rouge. */
@RestController
@RequestMapping("/api/v1/fournisseurs/{id}/liste-rouge/{exclusionId}/documents")
@PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_AO + "', '" + Roles.GESTIONNAIRE_CONTRAT
        + "', '" + Roles.LECTEUR + "')")
@RequiredArgsConstructor
class DocumentsListeRougeController {

    private final FournisseurService fournisseurs;
    private final Documents documents;

    @GetMapping
    List<DocumentJoint> lister(@PathVariable int id, @PathVariable int exclusionId) {
        return documents.lister(rattachement(id, exclusionId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_AO + "')")
    void deposer(@PathVariable int id, @PathVariable int exclusionId, @RequestParam @NotBlank @Size(max = 100) String nom,
                 @RequestParam(required = false) @Size(max = 100) String objet,
                 @RequestParam(required = false) @Size(max = 1000) String commentaire, @RequestParam MultipartFile fichier) {
        documents.deposer(rattachement(id, exclusionId), EchangeFichier.depot(nom, objet, commentaire, fichier));
    }

    @GetMapping("/{documentId}/fichier")
    ResponseEntity<byte[]> telecharger(@PathVariable int id, @PathVariable int exclusionId, @PathVariable int documentId) {
        return EchangeFichier.reponse(documents.lire(rattachement(id, exclusionId), documentId));
    }

    private Rattachement rattachement(int id, int exclusionId) {
        fournisseurs.exclusion(id, exclusionId);
        return new Rattachement(Rattachement.Type.LISTE_ROUGE, exclusionId);
    }
}
