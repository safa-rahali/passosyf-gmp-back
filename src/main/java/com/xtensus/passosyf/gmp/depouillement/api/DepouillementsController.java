package com.xtensus.passosyf.gmp.depouillement.api;

import com.xtensus.passosyf.gmp.appelsoffres.SuiviDepouillement.Avancement;
import com.xtensus.passosyf.gmp.depouillement.application.DepouillementService;
import com.xtensus.passosyf.gmp.depouillement.application.DepouillementService.Fiche;
import com.xtensus.passosyf.gmp.depouillement.application.DepouillementService.Prix;
import com.xtensus.passosyf.gmp.depouillement.application.RapportDepouillement;
import com.xtensus.passosyf.gmp.depouillement.domain.Ordre;
import com.xtensus.passosyf.gmp.shared.edition.Pdf;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Dépouillement ({@code id} : appel d'offres). Le service réserve les saisies à la commission. */
@RestController
@RequestMapping("/api/v1/depouillements")
@PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_AO + "', '" + Roles.COMMISSION + "', '" + Roles.LECTEUR + "')")
@RequiredArgsConstructor
class DepouillementsController {

    private final DepouillementService service;
    private final RapportDepouillement rapport;
    private final Pdf pdf;

    record Ouverture(@NotNull Ordre ordre) {
    }

    record Pieces(@NotNull List<@NotNull Integer> critereIds) {
    }

    record Notes(@NotNull Map<Integer, Integer> notes) {
    }

    record PrixPhase(@NotNull Integer phaseId, @NotNull @Digits(integer = 15, fraction = 3) BigDecimal montantHt, @NotNull Integer tvaId) {
    }

    record OffreFinanciere(@NotNull List<@NotNull @Valid PrixPhase> phases) {
    }

    record Validation(Integer soumissionId, @Size(max = 500) String motif) {
    }

    @GetMapping
    List<Avancement> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    Fiche obtenir(@PathVariable int id) {
        return service.obtenir(id);
    }

    @GetMapping("/{id}/pdf")
    ResponseEntity<byte[]> pdf(@PathVariable int id) {
        return pdf.repondre(rapport.produire(id));
    }

    @PostMapping("/{id}/ouverture")
    Fiche ouvrir(@PathVariable int id, @Valid @RequestBody Ouverture requete) {
        return service.ouvrir(id, requete.ordre());
    }

    @PutMapping("/{id}/fournisseurs/{fournisseurId}/pieces")
    Fiche examinerPieces(@PathVariable int id, @PathVariable int fournisseurId, @Valid @RequestBody Pieces requete) {
        return service.examinerPieces(id, fournisseurId, requete.critereIds());
    }

    @PostMapping("/{id}/pieces/validation")
    Fiche validerPieces(@PathVariable int id) {
        return service.validerPieces(id);
    }

    @PutMapping("/{id}/lots/{lotId}/soumissions/{soumissionId}/notes")
    Fiche noter(@PathVariable int id, @PathVariable int lotId, @PathVariable int soumissionId, @Valid @RequestBody Notes requete) {
        return service.noter(id, lotId, soumissionId, requete.notes());
    }

    @PutMapping("/{id}/lots/{lotId}/soumissions/{soumissionId}/offre")
    Fiche chiffrer(@PathVariable int id, @PathVariable int lotId, @PathVariable int soumissionId, @Valid @RequestBody OffreFinanciere requete) {
        return service.chiffrer(id, lotId, soumissionId, requete.phases().stream()
                .map(p -> new Prix(p.phaseId(), p.montantHt(), p.tvaId())).toList());
    }

    @PostMapping("/{id}/lots/{lotId}/validation")
    Fiche validerLot(@PathVariable int id, @PathVariable int lotId, @Valid @RequestBody Validation requete) {
        return service.validerLot(id, lotId, requete.soumissionId(), requete.motif());
    }
}
