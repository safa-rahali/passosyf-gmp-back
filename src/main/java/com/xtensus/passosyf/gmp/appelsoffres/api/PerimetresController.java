package com.xtensus.passosyf.gmp.appelsoffres.api;

import com.xtensus.passosyf.gmp.appelsoffres.application.PerimetreService;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.PerimetreJdbc.Autorite;
import com.xtensus.passosyf.gmp.appelsoffres.infrastructure.PerimetreJdbc.Perimetre;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import jakarta.validation.Valid;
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

/** Attribution des autorités contractantes aux utilisateurs. */
@RestController
@RequestMapping("/api/v1/perimetres")
@PreAuthorize("hasRole('" + Roles.ADMIN + "')")
@RequiredArgsConstructor
class PerimetresController {

    private final PerimetreService service;

    record PerimetreRequete(@NotBlank @Size(max = 254) String identifiant, @NotNull Integer autoriteId) {
    }

    @GetMapping("/autorites")
    List<Autorite> autorites() {
        return service.autorites();
    }

    @GetMapping
    List<Perimetre> lister() {
        return service.lister();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    void creer(@Valid @RequestBody PerimetreRequete r) {
        service.creer(r.identifiant().strip(), r.autoriteId());
    }

    @PutMapping("/{id}")
    void modifier(@PathVariable int id, @Valid @RequestBody PerimetreRequete r) {
        service.modifier(id, r.identifiant().strip(), r.autoriteId());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void supprimer(@PathVariable int id) {
        service.supprimer(id);
    }
}
