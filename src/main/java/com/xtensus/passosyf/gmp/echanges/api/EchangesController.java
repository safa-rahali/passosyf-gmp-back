package com.xtensus.passosyf.gmp.echanges.api;

import com.xtensus.passosyf.gmp.documents.EchangeFichier;
import com.xtensus.passosyf.gmp.echanges.application.EchangeService;
import com.xtensus.passosyf.gmp.echanges.application.EchangeService.Fiche;
import com.xtensus.passosyf.gmp.echanges.application.TypeEchange;
import com.xtensus.passosyf.gmp.echanges.infrastructure.EchangeJdbc.Echange;
import com.xtensus.passosyf.gmp.shared.error.BusinessException;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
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

/** Clarifications, correspondances et plaintes : {@code /api/v1/echanges/clarifications}, etc. */
@RestController
@RequestMapping("/api/v1/echanges/{type}")
@PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_AO + "', '" + Roles.LECTEUR + "')")
@RequiredArgsConstructor
class EchangesController {

    private final EchangeService service;

    @GetMapping
    List<Echange> lister(@PathVariable String type) {
        return service.lister(type(type));
    }

    @GetMapping("/{id}")
    Fiche obtenir(@PathVariable String type, @PathVariable int id) {
        return service.obtenir(type(type), id);
    }

    @PostMapping("/{id}/reponses")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_AO + "')")
    Fiche repondre(@PathVariable String type, @PathVariable int id, @RequestParam int etatId,
                   @RequestParam @NotBlank @Size(max = 1000) String message, @RequestParam(required = false) MultipartFile fichier) {
        return service.repondre(type(type), id, etatId, message,
                Optional.ofNullable(fichier).map(f -> EchangeFichier.depot("Réponse", null, null, f)));
    }

    @GetMapping("/{id}/messages/{messageId}/documents/{documentId}/fichier")
    ResponseEntity<byte[]> telecharger(@PathVariable String type, @PathVariable int id, @PathVariable int messageId,
                                       @PathVariable int documentId) {
        return EchangeFichier.reponse(service.lireDocument(type(type), id, messageId, documentId));
    }

    private static TypeEchange type(String segment) {
        return Stream.of(TypeEchange.values()).filter(t -> segment.equals(t.name().toLowerCase() + "s")).findFirst()
                .orElseThrow(() -> new BusinessException("GMP-ECHANGE-404", "Type d'échange inconnu.", HttpStatus.NOT_FOUND));
    }
}
