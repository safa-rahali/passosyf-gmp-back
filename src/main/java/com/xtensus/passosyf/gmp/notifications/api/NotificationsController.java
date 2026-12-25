package com.xtensus.passosyf.gmp.notifications.api;

import com.xtensus.passosyf.gmp.notifications.application.NotificationService;
import com.xtensus.passosyf.gmp.notifications.domain.TypeNotification;
import com.xtensus.passosyf.gmp.notifications.domain.TypeNotification.Repere;
import com.xtensus.passosyf.gmp.notifications.infrastructure.NotificationJdbc.Envoi;
import com.xtensus.passosyf.gmp.notifications.infrastructure.NotificationJdbc.Modele;
import com.xtensus.passosyf.gmp.shared.security.Roles;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Modèles d'e-mails et envois, réservés à {@code PPM_ADMIN}. */
@RestController
@RequestMapping("/api/v1/parametrage/notifications")
@PreAuthorize("hasRole('" + Roles.ADMIN + "')")
@RequiredArgsConstructor
class NotificationsController {

    private final NotificationService service;

    record RepereDto(String code, String libelle) {

        static RepereDto de(Repere repere) {
            return new RepereDto(repere.code(), repere.libelle());
        }
    }

    record NotificationDto(int id, String libelle, String description, boolean active, String objet, String message,
                           List<RepereDto> reperes) {

        static NotificationDto de(Modele modele) {
            TypeNotification type = modele.type();
            return new NotificationDto(modele.id(), type.getLibelle(), type.getDescription(), modele.active(), modele.objet(),
                    modele.message(), type.getReperes().stream().map(RepereDto::de).toList());
        }
    }

    record NotificationsDto(boolean serveur, List<NotificationDto> notifications) {
    }

    enum EtatEnvoi { ENVOYE, EN_ATTENTE, ECHEC }

    record EnvoiDto(int id, String notification, String destinataire, String adresse, String objet, LocalDateTime creeLe,
                    LocalDateTime envoyeLe, EtatEnvoi etat, String erreur) {

        static EnvoiDto de(Envoi envoi) {
            EtatEnvoi etat = envoi.envoyeLe() != null ? EtatEnvoi.ENVOYE
                    : NotificationService.enEchec(envoi) ? EtatEnvoi.ECHEC : EtatEnvoi.EN_ATTENTE;
            return new EnvoiDto(envoi.id(), TypeNotification.de(envoi.code()).getLibelle(), envoi.destinataire(), envoi.adresse(),
                    envoi.objet(), envoi.creeLe(), envoi.envoyeLe(), etat, envoi.erreur());
        }
    }

    record NotificationRequete(@NotNull Boolean active, @NotBlank @Size(max = 20) String objet,
                               @NotBlank @Size(max = 10000) String message) {
    }

    @GetMapping
    NotificationsDto lister() {
        NotificationService.Vue vue = service.lister();
        return new NotificationsDto(vue.serveur(), vue.modeles().stream().map(NotificationDto::de).toList());
    }

    @PutMapping("/{id}")
    NotificationDto modifier(@PathVariable int id, @Valid @RequestBody NotificationRequete requete) {
        return NotificationDto.de(service.modifier(id, requete.active(), requete.objet(), requete.message()));
    }

    @GetMapping("/envois")
    List<EnvoiDto> envois() {
        return service.derniersEnvois().stream().map(EnvoiDto::de).toList();
    }
}
