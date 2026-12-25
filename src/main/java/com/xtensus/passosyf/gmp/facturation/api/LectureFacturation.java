package com.xtensus.passosyf.gmp.facturation.api;

import com.xtensus.passosyf.gmp.shared.security.Roles;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.security.access.prepost.PreAuthorize;

/** Ouvert à tous les rôles qui suivent les contrats. */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.GESTIONNAIRE_CONTRAT + "', '" + Roles.SUIVI + "', '" + Roles.FINANCIER
        + "', '" + Roles.LECTEUR + "')")
@interface LectureFacturation {
}
