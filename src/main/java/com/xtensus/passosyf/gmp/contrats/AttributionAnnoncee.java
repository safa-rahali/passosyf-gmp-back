package com.xtensus.passosyf.gmp.contrats;

import java.util.List;

/**
 * L'attribution d'un contrat est à annoncer par e-mail.
 *
 * @param nonRetenus fournisseurs invités sans aucun lot attribué
 */
public record AttributionAnnoncee(int marcheId, String code, int appelOffresId, int titulaireId, List<Integer> nonRetenus) {
}
