package com.xtensus.passosyf.gmp.appelsoffres.api;

import com.xtensus.passosyf.gmp.appelsoffres.application.CahierService;
import com.xtensus.passosyf.gmp.appelsoffres.domain.Cahier;
import com.xtensus.passosyf.gmp.appelsoffres.domain.Cahier.CritereCahier;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Cahiers des charges et leurs critères. */
@RestController
@RequestMapping("/api/v1/cahiers-charges")
@RequiredArgsConstructor
class CahiersController {

    private final CahierService service;

    record Critere(@NotNull Integer critereId, @NotNull Integer typeId, boolean eliminatoire,
                   @PositiveOrZero Integer noteBareme, Integer operateurId, @PositiveOrZero Integer valeurLimite) {
    }

    record CahierRequete(@NotBlank @Size(max = 45) String code, @NotBlank @Size(max = 254) String libelle,
                         @NotNull List<@Valid @NotNull Critere> criteres) {

        List<CritereCahier> lignes() {
            return criteres.stream().map(c -> new CritereCahier(c.critereId(), c.typeId(), null, null, c.eliminatoire(),
                    c.noteBareme(), c.operateurId(), c.valeurLimite())).toList();
        }
    }

    @GetMapping
    List<Cahier> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    Cahier obtenir(@PathVariable int id) {
        return service.obtenir(id);
    }

    @EcritureAppelsOffres
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Cahier creer(@Valid @RequestBody CahierRequete r) {
        return service.creer(r.code(), r.libelle(), r.lignes());
    }

    @EcritureAppelsOffres
    @PutMapping("/{id}")
    Cahier modifier(@PathVariable int id, @Valid @RequestBody CahierRequete r) {
        return service.modifier(id, r.code(), r.libelle(), r.lignes());
    }

    @EcritureAppelsOffres
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void supprimer(@PathVariable int id) {
        service.supprimer(id);
    }
}
