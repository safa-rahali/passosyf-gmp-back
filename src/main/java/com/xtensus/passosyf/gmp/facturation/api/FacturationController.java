package com.xtensus.passosyf.gmp.facturation.api;

import com.xtensus.passosyf.gmp.facturation.application.Facturation;
import com.xtensus.passosyf.gmp.facturation.application.FacturationService;
import com.xtensus.passosyf.gmp.facturation.application.FacturesService;
import com.xtensus.passosyf.gmp.facturation.application.FacturesService.Entete;
import com.xtensus.passosyf.gmp.facturation.application.GarantiesService;
import com.xtensus.passosyf.gmp.facturation.application.GarantiesService.SaisieAvance;
import com.xtensus.passosyf.gmp.facturation.application.GarantiesService.SaisieCaution;
import com.xtensus.passosyf.gmp.facturation.domain.Caution;
import com.xtensus.passosyf.gmp.facturation.domain.Facture;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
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

/** Facturation des contrats. Chaque écriture rend la vue complète du contrat. */
@RestController
@RequestMapping("/api/v1/facturation")
@LectureFacturation
@RequiredArgsConstructor
class FacturationController {

    private final FacturationService facturation;
    private final GarantiesService garanties;
    private final FacturesService factures;

    /** @param lotId lot de l'avance ou avenant ; ignoré à la correction, comme le type */
    record DonneesCaution(@NotNull Caution.Type type, Integer lotId, @NotBlank @Size(max = 254) String banque,
                          @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 12, fraction = 3) BigDecimal montant,
                          @NotNull LocalDate dateProduction, @NotNull LocalDate dateReception) {

        SaisieCaution saisie() {
            return new SaisieCaution(type, lotId, banque, montant, dateProduction, dateReception);
        }
    }

    record DonneesAvance(@NotNull Integer lotId, @NotBlank @Size(max = 45) String intitule, @Size(max = 254) String description,
                         @NotNull LocalDate dateDemande, LocalDate dateAccord, @NotNull Integer modeReglementId, @NotNull Integer etatId,
                         @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("100") @Digits(integer = 3, fraction = 3)
                         BigDecimal pourcentage) {

        SaisieAvance saisie() {
            return new SaisieAvance(lotId, intitule, description, dateDemande, dateAccord, modeReglementId, etatId, pourcentage);
        }
    }

    /** @param phases part en pour cent par phase ; pour une facture, la part n'est pas lue */
    record NouvelleFacture(@NotNull Facture.Type type, @Size(max = 45) String numero, @NotBlank @Size(max = 254) String intitule,
                           @NotBlank @Size(max = 1000) String objet, @NotNull LocalDate dateEdition,
                           @NotEmpty Map<Integer, @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal> phases) {
    }

    record DonneesFacture(@Size(max = 45) String numero, @NotBlank @Size(max = 254) String intitule, @NotBlank @Size(max = 1000) String objet,
                          @NotNull LocalDate dateEdition, @NotNull Integer etatId) {
    }

    @GetMapping
    List<FacturationService.LigneContrat> lister() {
        return facturation.lister();
    }

    @GetMapping("/{marcheId}")
    Facturation obtenir(@PathVariable int marcheId) {
        return facturation.obtenir(marcheId);
    }

    @PostMapping("/{marcheId}/cautions")
    @EcritureFacturation
    @ResponseStatus(HttpStatus.CREATED)
    Facturation creerCaution(@PathVariable int marcheId, @Valid @RequestBody DonneesCaution requete) {
        return garanties.creerCaution(marcheId, requete.saisie());
    }

    @PutMapping("/{marcheId}/cautions/{id}")
    @EcritureFacturation
    Facturation modifierCaution(@PathVariable int marcheId, @PathVariable int id, @Valid @RequestBody DonneesCaution requete) {
        return garanties.modifierCaution(marcheId, id, requete.saisie());
    }

    @DeleteMapping("/{marcheId}/cautions/{id}")
    @EcritureFacturation
    Facturation supprimerCaution(@PathVariable int marcheId, @PathVariable int id) {
        return garanties.supprimerCaution(marcheId, id);
    }

    @PostMapping("/{marcheId}/avances")
    @EcritureFacturation
    @ResponseStatus(HttpStatus.CREATED)
    Facturation creerAvance(@PathVariable int marcheId, @Valid @RequestBody DonneesAvance requete) {
        return garanties.creerAvance(marcheId, requete.saisie());
    }

    @PutMapping("/{marcheId}/avances/{id}")
    @EcritureFacturation
    Facturation modifierAvance(@PathVariable int marcheId, @PathVariable int id, @Valid @RequestBody DonneesAvance requete) {
        return garanties.modifierAvance(marcheId, id, requete.saisie());
    }

    @DeleteMapping("/{marcheId}/avances/{id}")
    @EcritureFacturation
    Facturation supprimerAvance(@PathVariable int marcheId, @PathVariable int id) {
        return garanties.supprimerAvance(marcheId, id);
    }

    @PostMapping("/{marcheId}/factures")
    @EcritureFacturation
    @ResponseStatus(HttpStatus.CREATED)
    Facturation creerFacture(@PathVariable int marcheId, @Valid @RequestBody NouvelleFacture f) {
        return factures.creer(marcheId, f.type(), new Entete(f.numero(), f.intitule(), f.objet(), f.dateEdition()), f.phases());
    }

    @PutMapping("/{marcheId}/factures/{id}")
    @EcritureFacturation
    Facturation modifierFacture(@PathVariable int marcheId, @PathVariable int id, @Valid @RequestBody DonneesFacture f) {
        return factures.modifier(marcheId, id, new Entete(f.numero(), f.intitule(), f.objet(), f.dateEdition()), f.etatId());
    }

    @DeleteMapping("/{marcheId}/factures/{id}")
    @EcritureFacturation
    Facturation supprimerFacture(@PathVariable int marcheId, @PathVariable int id) {
        return factures.supprimer(marcheId, id);
    }
}
