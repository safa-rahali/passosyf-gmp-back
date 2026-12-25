package com.xtensus.passosyf.gmp.fournisseurs.api;

import com.xtensus.passosyf.gmp.documents.Documents;
import com.xtensus.passosyf.gmp.documents.Documents.DocumentJoint;
import com.xtensus.passosyf.gmp.documents.EchangeFichier;
import com.xtensus.passosyf.gmp.documents.Rattachement;
import com.xtensus.passosyf.gmp.fournisseurs.application.FournisseurService;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Pièces déposées par le fournisseur à son inscription, à lire avant d'activer son compte. */
@RestController
@RequestMapping("/api/v1/fournisseurs/{id}/documents")
@PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_AO + "', '" + Roles.GESTIONNAIRE_CONTRAT
        + "', '" + Roles.LECTEUR + "')")
@RequiredArgsConstructor
class DocumentsFournisseurController {

    private final FournisseurService fournisseurs;
    private final Documents documents;

    @GetMapping
    List<DocumentJoint> lister(@PathVariable int id) {
        return documents.lister(rattachement(id));
    }

    @GetMapping("/{documentId}/fichier")
    ResponseEntity<byte[]> telecharger(@PathVariable int id, @PathVariable int documentId) {
        return EchangeFichier.reponse(documents.lire(rattachement(id), documentId));
    }

    private Rattachement rattachement(int id) {
        fournisseurs.obtenir(id);
        return new Rattachement(Rattachement.Type.FOURNISSEUR, id);
    }
}
