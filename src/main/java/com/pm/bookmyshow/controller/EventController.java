package com.pm.bookmyshow.controller;

import com.pm.bookmyshow.DTO.EventRequestDTO;
import com.pm.bookmyshow.DTO.EventResponseDTO;
import com.pm.bookmyshow.security.AppUserPrincipal;
import com.pm.bookmyshow.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
// CHANGED: API is served under /events (no /api prefix).
@RequestMapping("/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @PostMapping
    ResponseEntity<EventResponseDTO> createEvent(
            @AuthenticationPrincipal AppUserPrincipal me,
            @Valid @RequestBody EventRequestDTO dto) {
        return ResponseEntity.ok(eventService.createEvent(dto, me.getUserId()));
    }

    @GetMapping("/trending")
    ResponseEntity<List<EventResponseDTO>> trendingEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size){
        page = Math.max(0, page);
        size = Math.clamp(size, 1, 50);
        List<EventResponseDTO> response = eventService.trendingEvents(size,page);

        return ResponseEntity.ok().body(response);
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


    @DeleteMapping("/{id}")
    ResponseEntity<Void> deleteEvent(
            @AuthenticationPrincipal AppUserPrincipal me,
            @PathVariable Long id) {
        eventService.deleteEvent(id, me.getUserId());
        return ResponseEntity.noContent().build();
    }
}
