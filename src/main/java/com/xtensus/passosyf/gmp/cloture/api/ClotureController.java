package com.xtensus.passosyf.gmp.cloture.api;

import com.xtensus.passosyf.gmp.cloture.application.Cloture;
import com.xtensus.passosyf.gmp.cloture.application.ClotureService;
import com.xtensus.passosyf.gmp.cloture.application.InterventionsService;
import com.xtensus.passosyf.gmp.cloture.application.InterventionsService.SaisieFiche;
import com.xtensus.passosyf.gmp.cloture.application.ReceptionsService;
import com.xtensus.passosyf.gmp.cloture.application.ReceptionsService.Saisie;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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

/** Réceptions, garantie et clôture des contrats. Chaque écriture rend la vue complète du contrat. */
@RestController
@RequestMapping("/api/v1/cloture")
@LectureCloture
@RequiredArgsConstructor
class ClotureController {

    private final ClotureService cloture;
    private final ReceptionsService receptions;
    private final InterventionsService interventions;

    /** @param garantieJours seulement pour un lot dont le contrat ne fixe pas la garantie */
    record DonneesEtape(@NotNull LocalDate date, @NotBlank @Size(max = 100) String libelle, @Size(max = 254) String description,
                        @Min(0) @Max(36500) Integer garantieJours) {

        Saisie saisie() {
            return new Saisie(date, libelle, description);
        }
    }

    record DonneesIntervention(@NotBlank @Size(max = 45) String libelle, @NotBlank @Size(max = 45) String objet, @NotNull LocalDate dateDemande,
                               @NotNull Integer typeId, @NotNull Integer prioriteId, @NotNull Integer statutId) {

        InterventionsService.Saisie saisie() {
            return new InterventionsService.Saisie(libelle, objet, dateDemande, typeId, prioriteId, statutId);
        }
    }

    record DonneesFiche(@NotNull LocalDate date, @NotBlank @Size(max = 45) String intervenant, @NotBlank @Size(max = 254) String commentaire) {

        SaisieFiche saisie() {
            return new SaisieFiche(date, intervenant, commentaire);
        }
    }

    @GetMapping
    List<ClotureService.LigneContrat> lister() {
        return cloture.lister();
    }

    @GetMapping("/{marcheId}")
    Cloture obtenir(@PathVariable int marcheId) {
        return cloture.obtenir(marcheId);
    }

    @EcritureCloture
    @PostMapping("/{marcheId}/lots/{lotId}/reception-provisoire")
    Cloture provisoire(@PathVariable int marcheId, @PathVariable int lotId, @Valid @RequestBody DonneesEtape e) {
        return receptions.provisoire(marcheId, lotId, e.saisie(), e.garantieJours());
    }

    @EcritureCloture
    @PostMapping("/{marcheId}/lots/{lotId}/reception-definitive")
    Cloture definitive(@PathVariable int marcheId, @PathVariable int lotId, @Valid @RequestBody DonneesEtape e) {
        return receptions.definitive(marcheId, lotId, e.saisie());
    }

    @EcritureCloture
    @PostMapping("/{marcheId}/reception-provisoire")
    Cloture provisoire(@PathVariable int marcheId, @Valid @RequestBody DonneesEtape e) {
        return receptions.provisoire(marcheId, e.saisie());
    }

    @EcritureCloture
    @PostMapping("/{marcheId}/reception-definitive")
    Cloture definitive(@PathVariable int marcheId, @Valid @RequestBody DonneesEtape e) {
        return receptions.definitive(marcheId, e.saisie());
    }

    @EcritureCloture
    @PostMapping("/{marcheId}/cloture")
    Cloture cloturer(@PathVariable int marcheId, @Valid @RequestBody DonneesEtape e) {
        return receptions.cloturer(marcheId, e.saisie());
    }

    @EcritureCloture
    @PostMapping("/{marcheId}/lots/{lotId}/interventions")
    @ResponseStatus(HttpStatus.CREATED)
    Cloture creerIntervention(@PathVariable int marcheId, @PathVariable int lotId, @Valid @RequestBody DonneesIntervention i) {
        return interventions.creer(marcheId, lotId, i.saisie());
    }

    @EcritureCloture
    @PutMapping("/{marcheId}/interventions/{id}")
    Cloture modifierIntervention(@PathVariable int marcheId, @PathVariable int id, @Valid @RequestBody DonneesIntervention i) {
        return interventions.modifier(marcheId, id, i.saisie());
    }

    @EcritureCloture
    @DeleteMapping("/{marcheId}/interventions/{id}")
    Cloture supprimerIntervention(@PathVariable int marcheId, @PathVariable int id) {
        return interventions.supprimer(marcheId, id);
    }

    @EcritureCloture
    @PostMapping("/{marcheId}/interventions/{id}/fiches")
    @ResponseStatus(HttpStatus.CREATED)
    Cloture creerFiche(@PathVariable int marcheId, @PathVariable int id, @Valid @RequestBody DonneesFiche f) {
        return interventions.creerFiche(marcheId, id, f.saisie());
    }

    @EcritureCloture
    @PutMapping("/{marcheId}/fiches-intervention/{id}")
    Cloture modifierFiche(@PathVariable int marcheId, @PathVariable int id, @Valid @RequestBody DonneesFiche f) {
        return interventions.modifierFiche(marcheId, id, f.saisie());
    }

    @EcritureCloture
    @DeleteMapping("/{marcheId}/fiches-intervention/{id}")
    Cloture supprimerFiche(@PathVariable int marcheId, @PathVariable int id) {
        return interventions.supprimerFiche(marcheId, id);
    }
}
