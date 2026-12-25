package com.xtensus.passosyf.gmp.contrats.api;

import com.xtensus.passosyf.gmp.contrats.application.ContratService;
import com.xtensus.passosyf.gmp.contrats.application.ContratService.AConclure;
import com.xtensus.passosyf.gmp.contrats.application.ContratService.Fiche;
import com.xtensus.passosyf.gmp.contrats.application.ContratService.Ligne;
import com.xtensus.passosyf.gmp.contrats.application.ContratService.Saisie;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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

/** Contrats. */
@RestController
@RequestMapping("/api/v1/contrats")
@LectureContrats
@RequiredArgsConstructor
class ContratsController {

    private final ContratService service;

    /** @param garanties période de garantie, en jours, par identifiant de lot */
    record Donnees(@NotBlank @Size(max = 100) String code, @NotBlank @Size(max = 254) String libelle, @NotBlank @Size(max = 500) String objet,
                   @NotNull LocalDate dateSignature, @NotNull Map<Integer, @NotNull @Min(0) @Max(36500) Integer> garanties) {

        Saisie saisie() {
            return new Saisie(code, libelle, objet, dateSignature, garanties);
        }
    }

    record Creation(@NotNull Integer appelOffresId, @NotNull @Valid Donnees contrat) {
    }

    record Resiliation(@NotNull Integer motifId, @NotNull LocalDate date, @Size(max = 500) String objet) {
    }

    @GetMapping
    List<Ligne> lister() {
        return service.lister();
    }

    @GetMapping("/a-conclure")
    @EcritureContrats
    List<AConclure> aConclure() {
        return service.aConclure();
    }

    @GetMapping("/{id}")
    Fiche obtenir(@PathVariable int id) {
        return service.obtenir(id);
    }

    @PostMapping
    @EcritureContrats
    @ResponseStatus(HttpStatus.CREATED)
    Fiche creer(@Valid @RequestBody Creation requete) {
        return service.creer(requete.appelOffresId(), requete.contrat().saisie());
    }

    @PutMapping("/{id}")
    @EcritureContrats
    Fiche modifier(@PathVariable int id, @Valid @RequestBody Donnees requete) {
        return service.modifier(id, requete.saisie());
    }

    @DeleteMapping("/{id}")
    @EcritureContrats
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void supprimer(@PathVariable int id) {
        service.supprimer(id);
    }

    @PostMapping("/{id}/resiliation")
    @EcritureContrats
    Fiche resilier(@PathVariable int id, @Valid @RequestBody Resiliation requete) {
        return service.resilier(id, requete.motifId(), requete.date(), requete.objet());
    }

    @PostMapping("/{id}/annonce")
    @EcritureContrats
    Fiche annoncer(@PathVariable int id) {
        return service.annoncer(id);
    }
}
