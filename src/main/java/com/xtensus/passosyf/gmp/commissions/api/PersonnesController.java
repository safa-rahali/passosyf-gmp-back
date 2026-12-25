package com.xtensus.passosyf.gmp.commissions.api;

import com.xtensus.passosyf.gmp.commissions.application.CommissionService;
import com.xtensus.passosyf.gmp.commissions.domain.Personne;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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

/**
 * Personnes pouvant siéger. Le rattachement à un compte ouvre l'accès aux dossiers d'une commission :
 * seul l'administrateur écrit ici.
 */
@RestController
@RequestMapping("/api/v1/personnes")
@PreAuthorize("hasRole('" + Roles.ADMIN + "')")
@RequiredArgsConstructor
class PersonnesController {

    private final CommissionService service;

    record PersonneRequete(@NotBlank @Size(max = 254) String nom, @NotBlank @Size(max = 254) String prenom,
                           @Size(max = 254) String identifiant) {

        Personne personne(int id) {
            return new Personne(id, nom.strip(), prenom.strip(),
                    identifiant == null || identifiant.isBlank() ? null : identifiant.strip());
        }
    }

    record NouvellePersonne(@NotNull @Positive Integer matricule, @NotBlank @Size(max = 254) String nom,
                            @NotBlank @Size(max = 254) String prenom, @Size(max = 254) String identifiant) {
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_AO + "')")
    List<Personne> lister() {
        return service.personnes();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    void creer(@Valid @RequestBody NouvellePersonne p) {
        service.creerPersonne(new PersonneRequete(p.nom(), p.prenom(), p.identifiant()).personne(p.matricule()));
    }

    @PutMapping("/{id}")
    void modifier(@PathVariable int id, @Valid @RequestBody PersonneRequete p) {
        service.modifierPersonne(p.personne(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void supprimer(@PathVariable int id) {
        service.supprimerPersonne(id);
    }
}
