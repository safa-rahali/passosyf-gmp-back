package com.xtensus.passosyf.gmp.appelsoffres.api;

import com.xtensus.passosyf.gmp.appelsoffres.application.AppelOffresService;
import com.xtensus.passosyf.gmp.appelsoffres.application.AppelOffresService.Fiche;
import com.xtensus.passosyf.gmp.appelsoffres.application.RapportAppelOffres;
import com.xtensus.passosyf.gmp.appelsoffres.domain.AppelOffres;
import com.xtensus.passosyf.gmp.appelsoffres.domain.DossierPpm;
import com.xtensus.passosyf.gmp.appelsoffres.domain.ParametreAppelOffres;
import com.xtensus.passosyf.gmp.appelsoffres.domain.SaisieAppelOffres;
import com.xtensus.passosyf.gmp.fournisseurs.Fournisseurs;
import com.xtensus.passosyf.gmp.shared.edition.Pdf;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Appels d'offres. Lecture : tous les rôles, dans leur périmètre. */
@RestController
@RequestMapping("/api/v1/appels-offres")
@RequiredArgsConstructor
class AppelsOffresController {

    private final AppelOffresService service;
    private final RapportAppelOffres rapport;
    private final Pdf pdf;

    record Affectation(@NotNull Integer id) {
    }

    record Invitations(@NotNull List<@NotNull Integer> fournisseurs) {
    }

    record Avis(@NotBlank @Size(max = 10000) String avis) {
    }

    record Annulation(@NotNull LocalDate date, @NotBlank @Size(max = 200) String raison,
                      @NotBlank @Size(max = 2000) String description) {
    }

    record ValeurParametre(@PositiveOrZero BigDecimal valeur, @Size(max = 500) String contenu) {
    }

    @GetMapping
    List<AppelOffres> lister() {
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

    @EcritureAppelsOffres
    @GetMapping("/dossiers-ppm")
    List<DossierPpm> dossiers() {
        return service.dossiersDisponibles();
    }

    @EcritureAppelsOffres
    @PostMapping("/dossiers-ppm/{dossierId}")
    @ResponseStatus(HttpStatus.CREATED)
    Fiche creer(@PathVariable int dossierId, @Valid @RequestBody SaisieAppelOffres saisie) {
        return service.creer(dossierId, saisie);
    }

    @EcritureAppelsOffres
    @PutMapping("/{id}")
    Fiche modifier(@PathVariable int id, @Valid @RequestBody SaisieAppelOffres saisie) {
        return service.modifier(id, saisie);
    }

    @EcritureAppelsOffres
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void supprimer(@PathVariable int id) {
        service.supprimer(id);
    }

    @EcritureAppelsOffres
    @PutMapping("/{id}/cahier")
    Fiche affecterCahier(@PathVariable int id, @Valid @RequestBody Affectation affectation) {
        return service.affecterCahier(id, affectation.id());
    }

    @EcritureAppelsOffres
    @PutMapping("/{id}/commission")
    Fiche affecterCommission(@PathVariable int id, @Valid @RequestBody Affectation affectation) {
        return service.affecterCommission(id, affectation.id());
    }

    @GetMapping("/{id}/fournisseurs")
    List<Fournisseurs.Resume> fournisseurs(@PathVariable int id) {
        return service.fournisseurs(id);
    }

    @EcritureAppelsOffres
    @PutMapping("/{id}/fournisseurs")
    List<Fournisseurs.Resume> inviter(@PathVariable int id, @Valid @RequestBody Invitations invitations) {
        return service.inviter(id, invitations.fournisseurs());
    }

    @EcritureAppelsOffres
    @PostMapping("/{id}/publication")
    Fiche publier(@PathVariable int id) {
        return service.publier(id);
    }

    @EcritureAppelsOffres
    @PutMapping("/{id}/avis")
    Fiche enregistrerAvis(@PathVariable int id, @Valid @RequestBody Avis avis) {
        return service.enregistrerAvis(id, avis.avis());
    }

    @EcritureAppelsOffres
    @PostMapping("/{id}/annulation")
    Fiche annuler(@PathVariable int id, @Valid @RequestBody Annulation a) {
        return service.annuler(id, a.date(), a.raison(), a.description());
    }

    @GetMapping("/{id}/parametres")
    List<ParametreAppelOffres> parametres(@PathVariable int id) {
        return service.parametres(id);
    }

    @EcritureAppelsOffres
    @PutMapping("/{id}/parametres/{parametreId}")
    ParametreAppelOffres modifierParametre(@PathVariable int id, @PathVariable int parametreId, @Valid @RequestBody ValeurParametre v) {
        return service.modifierParametre(id, parametreId, v.valeur(), v.contenu());
    }
}
