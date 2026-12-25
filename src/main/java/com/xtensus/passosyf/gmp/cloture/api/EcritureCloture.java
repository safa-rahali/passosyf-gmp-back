package com.xtensus.passosyf.gmp.cloture.api;

import com.xtensus.passosyf.gmp.shared.security.Roles;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.security.access.prepost.PreAuthorize;

/** Réservé à l'administrateur et au responsable du suivi. */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@PreAuthorize("hasAnyRole('" + Roles.ADMIN + "', '" + Roles.SUIVI + "')")
@interface EcritureCloture {
}
