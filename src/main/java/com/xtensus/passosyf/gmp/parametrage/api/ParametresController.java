package com.xtensus.passosyf.gmp.parametrage.api;

import com.xtensus.passosyf.gmp.parametrage.application.ParametreService;
import com.xtensus.passosyf.gmp.parametrage.domain.ParametreGeneral;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Paramètres généraux ({@code generaux}) et modèle des appels d'offres ({@code modele-ao}), réservés à {@code GMP_ADMIN}. */
@RestController
@RequestMapping("/api/v1/parametrage/parametres/{jeu}")
@PreAuthorize("hasRole('" + Roles.ADMIN + "')")
@RequiredArgsConstructor
class ParametresController {

    private final ParametreService service;

    record ParametreRequete(BigDecimal valeur, @Size(max = 500) String contenu) {
    }

    @GetMapping
    List<ParametreGeneral> lister(@PathVariable String jeu) {
        return service.lister(jeu);
    }

    @PutMapping("/{id}")
    ParametreGeneral modifier(@PathVariable String jeu, @PathVariable int id, @Valid @RequestBody ParametreRequete requete) {
        return service.modifier(jeu, id, requete.valeur(), requete.contenu());
    }
}
