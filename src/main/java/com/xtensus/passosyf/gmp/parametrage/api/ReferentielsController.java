package com.xtensus.passosyf.gmp.parametrage.api;

import com.xtensus.passosyf.gmp.parametrage.application.ReferentielService;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import java.util.List;
import java.util.Map;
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

/** Référentiels simples. Lecture : tout utilisateur connecté ; écriture : {@code GMP_ADMIN}. */
@RestController
@RequestMapping("/api/v1/parametrage/referentiels/{code}")
@RequiredArgsConstructor
class ReferentielsController {

    private static final String ADMIN = "hasRole('" + Roles.ADMIN + "')";

    private final ReferentielService service;

    @GetMapping
    List<Map<String, Object>> lister(@PathVariable String code) {
        return service.lister(code);
    }

    @GetMapping("/{id}")
    Map<String, Object> obtenir(@PathVariable String code, @PathVariable int id) {
        return service.obtenir(code, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ADMIN)
    Map<String, Object> creer(@PathVariable String code, @RequestBody Map<String, Object> saisie) {
        return service.creer(code, saisie);
    }

    @PutMapping("/{id}")
    @PreAuthorize(ADMIN)
    Map<String, Object> modifier(@PathVariable String code, @PathVariable int id, @RequestBody Map<String, Object> saisie) {
        return service.modifier(code, id, saisie);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ADMIN)
    void supprimer(@PathVariable String code, @PathVariable int id) {
        service.supprimer(code, id);
    }
}
