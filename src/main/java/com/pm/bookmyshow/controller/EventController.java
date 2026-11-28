package com.pm.bookmyshow.controller;


import com.pm.bookmyshow.DTO.EventRequestDTO;
import com.pm.bookmyshow.DTO.EventResponseDTO;
import com.pm.bookmyshow.service.EventService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {
    private final EventService eventService;

    @PostMapping
    ResponseEntity<EventResponseDTO> createEvent(@RequestBody EventRequestDTO dto){
        EventResponseDTO response = eventService.createEvent(dto);

        return ResponseEntity.ok().body(response);
    }

    @GetMapping
    ResponseEntity<Page<EventResponseDTO>> getAllEvents(@RequestParam(defaultValue = "0") int page,
                                                         @RequestParam(defaultValue = "12") int size){
        Page<EventResponseDTO> response = eventService.getAllEvents(page, size);

        return ResponseEntity.ok().body(response);
    }

    @GetMapping("/{id}")
    ResponseEntity<EventResponseDTO> getSpecificEvent(@PathVariable Long id){
        EventResponseDTO response = eventService.getSpecificEvent(id);

        return ResponseEntity.ok().body(response);
    }
}
