package fr.bsf.passeport.infrastructure.security;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Test routes protected the way the future controllers will be. */
@RestController
class SpaceProbeController {

    @GetMapping("/api/v1/probe/common")
    String common() {
        return "ok";
    }

    // Without @PreAuthorize: only the address protects them
    @GetMapping({"/api/v1/apprentice/probe", "/api/v1/validator/probe"})
    String protectedByAddress() {
        return "ok";
    }

    @GetMapping("/api/v1/probe/apprentice")
    @PreAuthorize("hasAuthority('SPACE_APPRENTICE')")
    String apprentice() {
        return "ok";
    }

    @GetMapping("/api/v1/probe/validator")
    @PreAuthorize("hasAuthority('SPACE_VALIDATOR')")
    String validator() {
        return "ok";
    }
}
