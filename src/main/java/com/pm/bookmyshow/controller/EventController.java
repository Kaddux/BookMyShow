package com.pm.bookmyshow.controller;

import com.pm.bookmyshow.DTO.EventRequestDTO;
import com.pm.bookmyshow.DTO.EventResponseDTO;
import com.pm.bookmyshow.security.AppUserPrincipal;
import com.pm.bookmyshow.service.EventService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
// CHANGED: API is served under /events (no /api prefix).
@RequestMapping("/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @PostMapping
    ResponseEntity<EventResponseDTO> createEvent(
            @AuthenticationPrincipal AppUserPrincipal me,
            @RequestBody EventRequestDTO dto) {
        return ResponseEntity.ok(eventService.createEvent(dto, me.getUserId()));
    }

    @GetMapping
    ResponseEntity<Page<EventResponseDTO>> getAllEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(eventService.getAllEvents(page, size));
    }

    @GetMapping("/{id}")
    ResponseEntity<EventResponseDTO> getSpecificEvent(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.getSpecificEvent(id));
    }

    // NEW: only the organizer (the caller) may update an event.
    @PutMapping("/{id}")
    ResponseEntity<EventResponseDTO> updateEvent(
            @AuthenticationPrincipal AppUserPrincipal me,
            @PathVariable Long id,
            @RequestBody EventRequestDTO dto) {
        return ResponseEntity.ok(eventService.updateEvent(id, dto, me.getUserId()));
    }

    // NEW: only the organizer (the caller) may delete an event.
    @DeleteMapping("/{id}")
    ResponseEntity<Void> deleteEvent(
            @AuthenticationPrincipal AppUserPrincipal me,
            @PathVariable Long id) {
        eventService.deleteEvent(id, me.getUserId());
        return ResponseEntity.noContent().build();
    }
}
