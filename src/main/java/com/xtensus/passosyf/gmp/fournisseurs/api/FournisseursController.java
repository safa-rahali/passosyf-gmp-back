package com.xtensus.passosyf.gmp.fournisseurs.api;

import com.xtensus.passosyf.gmp.fournisseurs.application.FournisseurService;
import com.xtensus.passosyf.gmp.fournisseurs.application.FournisseurService.Fiche;
import com.xtensus.passosyf.gmp.fournisseurs.domain.Exclusion;
import com.xtensus.passosyf.gmp.fournisseurs.domain.IdentiteFournisseur;
import com.xtensus.passosyf.gmp.fournisseurs.domain.ResumeFournisseur;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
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

/** Fournisseurs. Écriture : administrateur et gestionnaire des appels d'offres. */
@RestController
@RequestMapping("/api/v1/fournisseurs")
@PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_AO + "', '" + Roles.GESTIONNAIRE_CONTRAT
        + "', '" + Roles.LECTEUR + "')")
@RequiredArgsConstructor
class FournisseursController {

    private static final String ECRITURE = "hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_AO + "')";

    private final FournisseurService service;

    record Compte(@NotNull Boolean actif) {
    }

    record ExclusionRequete(@NotNull Integer motifId, @NotNull LocalDate debut, LocalDate fin,
                            @Size(max = 1000) String decision) {

        Exclusion exclusion(int id) {
            return new Exclusion(id, motifId, debut, fin, decision);
        }
    }

    @GetMapping
    List<ResumeFournisseur> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    Fiche obtenir(@PathVariable int id) {
        return service.obtenir(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ECRITURE)
    Fiche creer(@Valid @RequestBody IdentiteFournisseur identite) {
        return service.creer(identite);
    }

    @PutMapping("/{id}")
    @PreAuthorize(ECRITURE)
    Fiche modifier(@PathVariable int id, @Valid @RequestBody IdentiteFournisseur identite) {
        return service.modifier(id, identite);
    }

    @PutMapping("/{id}/compte")
    @PreAuthorize(ECRITURE)
    Fiche changerCompte(@PathVariable int id, @Valid @RequestBody Compte compte) {
        return service.changerCompte(id, compte.actif());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ECRITURE)
    void supprimer(@PathVariable int id) {
        service.supprimer(id);
    }

    @GetMapping("/{id}/liste-rouge")
    List<Exclusion> exclusions(@PathVariable int id) {
        return service.exclusions(id);
    }

    @PostMapping("/{id}/liste-rouge")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ECRITURE)
    void exclure(@PathVariable int id, @Valid @RequestBody ExclusionRequete requete) {
        service.exclure(id, requete.exclusion(0));
    }

    @PutMapping("/{id}/liste-rouge/{exclusionId}")
    @PreAuthorize(ECRITURE)
    void modifierExclusion(@PathVariable int id, @PathVariable int exclusionId, @Valid @RequestBody ExclusionRequete requete) {
        service.modifierExclusion(id, requete.exclusion(exclusionId));
    }

    @DeleteMapping("/{id}/liste-rouge/{exclusionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ECRITURE)
    void supprimerExclusion(@PathVariable int id, @PathVariable int exclusionId) {
        service.supprimerExclusion(id, exclusionId);
    }
}
