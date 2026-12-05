package com.pm.bookmyshow.controller;

import com.pm.bookmyshow.DTO.RegistrationDTO;
import com.pm.bookmyshow.DTO.RegistrationResponseDTO;
import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.security.AppUserPrincipal;
import com.pm.bookmyshow.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
// CHANGED: API is served under /registrations (was /api/register).
@RequestMapping("/registrations")
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;

    @PostMapping
    ResponseEntity<RegistrationResponseDTO> registerUserForEvent(
            @AuthenticationPrincipal AppUserPrincipal me,
            @RequestBody RegistrationDTO dto) {
        return ResponseEntity.ok(registrationService.registerForEvent(dto, me.getUserId()));
    }

    @GetMapping("/{id}")
    ResponseEntity<RegistrationResponseDTO> getSpecificRegistration(
            @AuthenticationPrincipal AppUserPrincipal me,
            @PathVariable Long id
    ){
        RegistrationResponseDTO dto = registrationService.getRegistrationById(id);

        return ResponseEntity.ok().body(dto);
    }

    @GetMapping
    ResponseEntity<Page<RegistrationResponseDTO>> getRegistrations(
            @AuthenticationPrincipal AppUserPrincipal me,
            @RequestParam(required = false) RegistrationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(
                registrationService.getRegistrations(me.getUserId(), status, size, page));
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> cancelRegistration(
            @AuthenticationPrincipal AppUserPrincipal me,
            @PathVariable Long id) {
        registrationService.cancelRegistration(id, me.getUserId());
        return ResponseEntity.noContent().build();
    }
}
