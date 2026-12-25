package com.xtensus.passosyf.gmp.pilotage.api;

import com.xtensus.passosyf.gmp.pilotage.application.TableauDeBordService;
import com.xtensus.passosyf.gmp.pilotage.application.TableauDeBordService.TableauDeBord;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tableau de bord. Ouvert à tous les rôles, chacun dans son périmètre. */
@RestController
@RequestMapping("/api/v1/pilotage")
@RequiredArgsConstructor
class PilotageController {

    private final TableauDeBordService service;

    @GetMapping
    TableauDeBord obtenir() {
        return service.obtenir();
    }
}
