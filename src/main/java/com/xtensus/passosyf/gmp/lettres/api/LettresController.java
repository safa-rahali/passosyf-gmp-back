package com.xtensus.passosyf.gmp.lettres.api;

import com.xtensus.passosyf.gmp.lettres.application.LettreService;
import com.xtensus.passosyf.gmp.lettres.domain.Lettre;
import com.xtensus.passosyf.gmp.lettres.domain.Modele;
import com.xtensus.passosyf.gmp.lettres.domain.TypeLettre;
import com.xtensus.passosyf.gmp.shared.edition.Pdf;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Lettres. Chaque rôle ne voit que les types de lettre qui le concernent. */
@RestController
@RequestMapping("/api/v1/lettres")
@RequiredArgsConstructor
class LettresController {

    private final LettreService service;
    private final Pdf pdf;

    record Acceptation(@NotNull Integer contratId) {
    }

    record Relance(@NotNull Integer appelOffresId, @NotNull Integer fournisseurId) {
    }

    record Texte(@NotBlank @Size(max = 254) String objet, @NotBlank @Size(max = 5000) String corps) {
    }

    record ModeleLettre(TypeLettre type, String libelle, List<String> reperes, String objet, String corps) {

        static ModeleLettre de(Modele m) {
            return new ModeleLettre(m.type(), m.type().getLibelle(), m.type().getReperes(), m.objet(), m.corps());
        }
    }

    @GetMapping
    List<Lettre> lister() {
        return service.lister();
    }

    @GetMapping("/{id}/pdf")
    ResponseEntity<byte[]> pdf(@PathVariable int id) {
        Lettre l = service.obtenir(id);
        return pdf.repondre(new com.xtensus.passosyf.gmp.shared.edition.Lettre(l.reference(), l.creeeLe().toLocalDate(), l.destinataire(),
                l.objet(), l.corps()));
    }

    @PostMapping("/acceptation")
    @PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_CONTRAT + "')")
    @ResponseStatus(HttpStatus.CREATED)
    Lettre accepter(@Valid @RequestBody Acceptation requete) {
        return service.accepter(requete.contratId());
    }

    /** Le service vérifie que l'utilisateur est membre de la commission de l'appel d'offres. */
    @PostMapping("/relance")
    @PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.COMMISSION + "')")
    @ResponseStatus(HttpStatus.CREATED)
    Lettre relancer(@Valid @RequestBody Relance requete) {
        return service.relancer(requete.appelOffresId(), requete.fournisseurId());
    }

    @GetMapping("/modeles")
    @PreAuthorize("hasRole('" + Roles.ADMIN + "')")
    List<ModeleLettre> modeles() {
        return service.modeles().stream().map(ModeleLettre::de).toList();
    }

    @PutMapping("/modeles/{type}")
    @PreAuthorize("hasRole('" + Roles.ADMIN + "')")
    ModeleLettre modifier(@PathVariable TypeLettre type, @Valid @RequestBody Texte requete) {
        return ModeleLettre.de(service.modifier(new Modele(type, requete.objet(), requete.corps())));
    }
}
