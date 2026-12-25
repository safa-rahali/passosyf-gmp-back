package com.xtensus.passosyf.gmp.execution.api;

import com.xtensus.passosyf.gmp.execution.application.AvenantsService;
import com.xtensus.passosyf.gmp.execution.application.Execution;
import com.xtensus.passosyf.gmp.execution.application.ExecutionService;
import com.xtensus.passosyf.gmp.execution.application.PhasesService;
import com.xtensus.passosyf.gmp.execution.application.PhasesService.SaisieFiche;
import com.xtensus.passosyf.gmp.execution.application.PhasesService.SaisieOrdre;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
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

/** Exécution des contrats. Chaque écriture rend la vue complète du contrat, dont les états ont pu changer. */
@RestController
@RequestMapping("/api/v1/execution")
@LectureExecution
@RequiredArgsConstructor
class ExecutionController {

    private final ExecutionService execution;
    private final PhasesService phases;
    private final AvenantsService avenants;

    record Ordre(@NotBlank @Size(max = 254) String libelle, @NotNull LocalDate dateEffet, @NotNull LocalDate dateEdition) {

        SaisieOrdre saisie() {
            return new SaisieOrdre(libelle, dateEffet, dateEdition);
        }
    }

    record Fiche(@NotNull Integer typeId, @NotBlank @Size(max = 254) String libelle, @NotBlank @Size(max = 1000) String objet,
                 @NotNull LocalDate dateEdition, boolean reserve) {

        SaisieFiche saisie() {
            return new SaisieFiche(typeId, libelle, objet, dateEdition, reserve);
        }
    }

    /** @param avancement 100 % est posé par la finalisation */
    record Suivi(@NotNull @Min(0) @Max(99) @Digits(integer = 2, fraction = 2) BigDecimal avancement, @Min(1) @Max(32767) Integer dureePrevue) {
    }

    record Finalisation(@NotNull LocalDate date) {
    }

    record Validation(@NotNull LocalDate date, @Min(0) int interruptionJours, @Size(max = 500) String description) {
    }

    /** La phase de l'avenant porte ces textes précédés de « PhaseAvenant_ », dans des colonnes de 254 caractères. */
    record DonneesAvenant(@NotBlank @Size(max = 100) String code, @NotBlank @Size(max = 240) String libelle, @NotBlank @Size(max = 240) String objet,
                          @NotNull Integer secteurId, @NotNull Integer tvaId, @NotNull @Min(1) @Max(32767) Integer dureeExecution,
                          @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("100") @Digits(integer = 3, fraction = 3)
                          BigDecimal pourcentage) {

        AvenantsService.Saisie saisie() {
            return new AvenantsService.Saisie(code, libelle, objet, secteurId, tvaId, dureeExecution, pourcentage);
        }
    }

    @GetMapping
    List<ExecutionService.Ligne> lister() {
        return execution.lister();
    }

    @GetMapping("/{marcheId}")
    Execution obtenir(@PathVariable int marcheId) {
        return execution.obtenir(marcheId);
    }

    @PostMapping("/{marcheId}/phases/{phaseId}/ordres-service")
    @EcritureSuivi
    @ResponseStatus(HttpStatus.CREATED)
    Execution creerOrdre(@PathVariable int marcheId, @PathVariable int phaseId, @Valid @RequestBody Ordre requete) {
        return phases.creerOrdre(marcheId, phaseId, requete.saisie());
    }

    @PutMapping("/{marcheId}/ordres-service/{id}")
    @EcritureSuivi
    Execution modifierOrdre(@PathVariable int marcheId, @PathVariable int id, @Valid @RequestBody Ordre requete) {
        return phases.modifierOrdre(marcheId, id, requete.saisie());
    }

    @DeleteMapping("/{marcheId}/ordres-service/{id}")
    @EcritureSuivi
    Execution supprimerOrdre(@PathVariable int marcheId, @PathVariable int id) {
        return phases.supprimerOrdre(marcheId, id);
    }

    @PostMapping("/{marcheId}/phases/{phaseId}/fiches")
    @EcritureSuivi
    @ResponseStatus(HttpStatus.CREATED)
    Execution creerFiche(@PathVariable int marcheId, @PathVariable int phaseId, @Valid @RequestBody Fiche requete) {
        return phases.creerFiche(marcheId, phaseId, requete.saisie());
    }

    @PutMapping("/{marcheId}/fiches/{id}")
    @EcritureSuivi
    Execution modifierFiche(@PathVariable int marcheId, @PathVariable int id, @Valid @RequestBody Fiche requete) {
        return phases.modifierFiche(marcheId, id, requete.saisie());
    }

    @DeleteMapping("/{marcheId}/fiches/{id}")
    @EcritureSuivi
    Execution supprimerFiche(@PathVariable int marcheId, @PathVariable int id) {
        return phases.supprimerFiche(marcheId, id);
    }

    @PutMapping("/{marcheId}/phases/{phaseId}/avancement")
    @EcritureSuivi
    Execution suivre(@PathVariable int marcheId, @PathVariable int phaseId, @Valid @RequestBody Suivi requete) {
        return phases.suivre(marcheId, phaseId, requete.avancement(), requete.dureePrevue());
    }

    @PostMapping("/{marcheId}/phases/{phaseId}/finalisation")
    @EcritureSuivi
    Execution finaliser(@PathVariable int marcheId, @PathVariable int phaseId, @Valid @RequestBody Finalisation requete) {
        return phases.finaliser(marcheId, phaseId, requete.date());
    }

    @PostMapping("/{marcheId}/phases/{phaseId}/validation")
    @EcritureSuivi
    Execution valider(@PathVariable int marcheId, @PathVariable int phaseId, @Valid @RequestBody Validation requete) {
        return phases.valider(marcheId, phaseId, requete.date(), requete.interruptionJours(), requete.description());
    }

    @PostMapping("/{marcheId}/avenants")
    @EcritureAvenants
    @ResponseStatus(HttpStatus.CREATED)
    Execution creerAvenant(@PathVariable int marcheId, @Valid @RequestBody DonneesAvenant requete) {
        return avenants.creer(marcheId, requete.saisie());
    }

    @PutMapping("/{marcheId}/avenants/{id}")
    @EcritureAvenants
    Execution modifierAvenant(@PathVariable int marcheId, @PathVariable int id, @Valid @RequestBody DonneesAvenant requete) {
        return avenants.modifier(marcheId, id, requete.saisie());
    }

    @DeleteMapping("/{marcheId}/avenants/{id}")
    @EcritureAvenants
    Execution supprimerAvenant(@PathVariable int marcheId, @PathVariable int id) {
        return avenants.supprimer(marcheId, id);
    }
}
