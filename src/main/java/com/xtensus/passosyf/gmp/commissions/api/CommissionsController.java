package com.xtensus.passosyf.gmp.commissions.api;

import com.xtensus.passosyf.gmp.commissions.application.CommissionService;
import com.xtensus.passosyf.gmp.commissions.application.CommissionService.Fiche;
import com.xtensus.passosyf.gmp.commissions.domain.Commission;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Commissions. Écriture : administrateur et gestionnaire des appels d'offres. */
@RestController
@RequestMapping("/api/v1/commissions")
@PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_AO + "', '" + Roles.COMMISSION + "', '"
        + Roles.LECTEUR + "')")
@RequiredArgsConstructor
class CommissionsController {

    private static final String ECRITURE = "hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_AO + "')";

    private final CommissionService service;

    /** Au moins deux membres, président compris ; deux chiffres au plus, comme l'ancien formulaire. */
    record CommissionRequete(@NotBlank @Size(max = 254) String intitule, @NotBlank @Size(max = 254) String objet,
                             @NotNull @Min(2) @Max(99) Integer nombreMembres) {
    }

    record Composition(@NotNull Integer presidentId, @NotNull List<@NotNull Integer> membres) {
    }

    @GetMapping
    List<Commission> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    Fiche obtenir(@PathVariable int id) {
        return service.obtenir(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ECRITURE)
    Fiche creer(@Valid @RequestBody CommissionRequete r) {
        return service.creer(r.intitule(), r.objet(), r.nombreMembres());
    }

    @PutMapping("/{id}")
    @PreAuthorize(ECRITURE)
    Fiche modifier(@PathVariable int id, @Valid @RequestBody CommissionRequete r) {
        return service.modifier(id, r.intitule(), r.objet(), r.nombreMembres());
    }

    @PutMapping("/{id}/composition")
    @PreAuthorize(ECRITURE)
    Fiche composer(@PathVariable int id, @Valid @RequestBody Composition c) {
        return service.composer(id, c.presidentId(), c.membres());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ECRITURE)
    void supprimer(@PathVariable int id) {
        service.supprimer(id);
    }
}
