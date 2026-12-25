package com.xtensus.passosyf.gmp.parametrage.api;

import com.xtensus.passosyf.gmp.parametrage.application.CriteresCategorieService;
import com.xtensus.passosyf.gmp.parametrage.domain.CritereCategorie;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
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

/** Critères affectés à une catégorie de projet. Lecture : tout utilisateur connecté ; écriture : {@code GMP_ADMIN}. */
@RestController
@RequestMapping("/api/v1/parametrage/categories-projet/{categorieId}/criteres")
@RequiredArgsConstructor
class CriteresCategorieController {

    private static final String ADMIN = "hasRole('" + Roles.ADMIN + "')";

    private final CriteresCategorieService service;

    record Affectation(@NotNull Integer critereId) {
    }

    record Valeurs(Integer operateurId, boolean eliminatoire, @PositiveOrZero Integer noteBareme,
                   @PositiveOrZero Integer valeurLimite) {
    }

    @GetMapping
    List<CritereCategorie> lister(@PathVariable int categorieId) {
        return service.lister(categorieId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ADMIN)
    List<CritereCategorie> affecter(@PathVariable int categorieId, @Valid @RequestBody Affectation requete) {
        return service.affecter(categorieId, requete.critereId());
    }

    @PutMapping("/{critereId}")
    @PreAuthorize(ADMIN)
    List<CritereCategorie> modifier(@PathVariable int categorieId, @PathVariable int critereId,
                                    @Valid @RequestBody Valeurs v) {
        return service.modifier(categorieId, critereId, v.operateurId(), v.eliminatoire(), v.noteBareme(), v.valeurLimite());
    }

    @DeleteMapping("/{critereId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ADMIN)
    void retirer(@PathVariable int categorieId, @PathVariable int critereId) {
        service.retirer(categorieId, critereId);
    }
}
