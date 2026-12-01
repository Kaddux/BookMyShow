package com.pm.bookmyshow.controller;

import com.pm.bookmyshow.DTO.RegistrationDTO;
import com.pm.bookmyshow.DTO.RegistrationResponseDTO;
import com.pm.bookmyshow.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/register")
@RequiredArgsConstructor
public class RegistrationController {
    private final RegistrationService registrationService;

    @PostMapping
    ResponseEntity<RegistrationResponseDTO> registerUserForEvent(@RequestBody RegistrationDTO dto){
        RegistrationResponseDTO registration = registrationService.registerForEvent(dto);

        return ResponseEntity.ok().body(registration);
    }
    @GetMapping
    ResponseEntity<Page<RegistrationResponseDTO>> getAllUserRegistrations(@RequestParam UUID userId,
                                                                          @RequestParam(defaultValue = "0") int page,
                                                                          @RequestParam(defaultValue = "12") int size){
        Page<RegistrationResponseDTO> pages = registrationService.getAllUserRegistrations(userId,size,page);

        return ResponseEntity.ok().body(pages);
    }
    @GetMapping("/cancelled")
    ResponseEntity<Page<RegistrationResponseDTO>> getAllCancelledRegistrations(@RequestParam UUID userId,
                                                                               @RequestParam(defaultValue = "0") int page,
                                                                               @RequestParam(defaultValue = "12") int size){
        Page<RegistrationResponseDTO> pages = registrationService.getAllCancelledRegistrations(userId,size,page);

        return ResponseEntity.ok().body(pages);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> cancelRegistration(@PathVariable Long id, @RequestParam UUID userId, @RequestParam Long eventId){
        registrationService.cancelRegistration(id, userId,eventId);

        return ResponseEntity.noContent().build();
    }
}
