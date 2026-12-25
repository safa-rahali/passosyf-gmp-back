package com.xtensus.passosyf.gmp.shared.error;

import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduit les exceptions en réponses RFC 7807. L'ancienne application ignorait la plupart des
 * erreurs (anomalie A22) : toute erreur est journalisée côté serveur et signalée au client, sans
 * détail technique.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    public static final String PROPRIETE_CODE = "code";

    @ExceptionHandler(BusinessException.class)
    ProblemDetail regleDeGestion(BusinessException ex) {
        log.info("Règle de gestion {} : {}", ex.getCode(), ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
        pd.setTitle("Règle de gestion non respectée");
        pd.setProperty(PROPRIETE_CODE, ex.getCode());
        return pd;
    }

    /** Droits insuffisants (rôle Keycloak manquant) : 403, et non une erreur interne. */
    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail accesRefuse(AccessDeniedException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN,
                "Vous n'avez pas les droits nécessaires pour cette action.");
        pd.setTitle("Accès refusé");
        pd.setProperty(PROPRIETE_CODE, "GMP-SEC-403");
        return pd;
    }

    /** Erreurs de saisie : 400 avec le message de chaque champ en erreur. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> erreurs.putIfAbsent(e.getField(), e.getDefaultMessage()));
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, String.join(" ", erreurs.values()));
        pd.setTitle("Saisie invalide");
        pd.setProperty(PROPRIETE_CODE, "GMP-VALID-400");
        pd.setProperty("erreurs", erreurs);
        return ResponseEntity.badRequest().body(pd);
    }

    /** Paramètre de formulaire absent, vide ou trop long. */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex, HttpHeaders headers,
                                                                             HttpStatusCode status, WebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, String.join(" ",
                ex.getAllErrors().stream().map(MessageSourceResolvable::getDefaultMessage).toList()));
        pd.setTitle("Saisie invalide");
        pd.setProperty(PROPRIETE_CODE, "GMP-VALID-400");
        return ResponseEntity.badRequest().body(pd);
    }

    /** Fichier déposé plus gros que la limite (GMP_TAILLE_MAX_FICHIER). */
    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex, HttpHeaders headers,
                                                                           HttpStatusCode status, WebRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONTENT_TOO_LARGE, "Le fichier est trop volumineux.");
        pd.setTitle("Fichier refusé");
        pd.setProperty(PROPRIETE_CODE, "GMP-DOC-413");
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).body(pd);
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail erreurInattendue(Exception ex) {
        log.error("Erreur inattendue", ex);
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Une erreur inattendue s'est produite.");
        pd.setTitle("Erreur interne");
        pd.setProperty(PROPRIETE_CODE, "GMP-TECH-500");
        return pd;
    }
}
