package com.xtensus.passosyf.gmp.appelsoffres.api;

import com.xtensus.passosyf.gmp.appelsoffres.application.LotService;
import com.xtensus.passosyf.gmp.appelsoffres.domain.Lot;
import com.xtensus.passosyf.gmp.appelsoffres.domain.Phase;
import com.xtensus.passosyf.gmp.appelsoffres.domain.SaisieLot;
import com.xtensus.passosyf.gmp.appelsoffres.domain.SaisiePhase;
import jakarta.validation.Valid;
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

/** Lots et phases d'un appel d'offres. */
@RestController
@RequestMapping("/api/v1/appels-offres/{aoId}/lots")
@RequiredArgsConstructor
class LotsController {

    private final LotService service;

    @GetMapping
    List<Lot> lister(@PathVariable int aoId) {
        return service.lister(aoId);
    }

    @EcritureAppelsOffres
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    List<Lot> creer(@PathVariable int aoId, @Valid @RequestBody SaisieLot saisie) {
        return service.creer(aoId, saisie);
    }

    @EcritureAppelsOffres
    @PutMapping("/{lotId}")
    List<Lot> modifier(@PathVariable int aoId, @PathVariable int lotId, @Valid @RequestBody SaisieLot saisie) {
        return service.modifier(aoId, lotId, saisie);
    }

    @EcritureAppelsOffres
    @DeleteMapping("/{lotId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void supprimer(@PathVariable int aoId, @PathVariable int lotId) {
        service.supprimer(aoId, lotId);
    }

    @GetMapping("/{lotId}/phases")
    List<Phase> phases(@PathVariable int aoId, @PathVariable int lotId) {
        return service.phases(aoId, lotId);
    }

    @EcritureAppelsOffres
    @PostMapping("/{lotId}/phases")
    @ResponseStatus(HttpStatus.CREATED)
    List<Phase> creerPhase(@PathVariable int aoId, @PathVariable int lotId, @Valid @RequestBody SaisiePhase saisie) {
        return service.creerPhase(aoId, lotId, saisie);
    }

    @EcritureAppelsOffres
    @PutMapping("/{lotId}/phases/{phaseId}")
    List<Phase> modifierPhase(@PathVariable int aoId, @PathVariable int lotId, @PathVariable int phaseId,
                              @Valid @RequestBody SaisiePhase saisie) {
        return service.modifierPhase(aoId, lotId, phaseId, saisie);
    }

    @EcritureAppelsOffres
    @DeleteMapping("/{lotId}/phases/{phaseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void supprimerPhase(@PathVariable int aoId, @PathVariable int lotId, @PathVariable int phaseId) {
        service.supprimerPhase(aoId, lotId, phaseId);
    }
}
