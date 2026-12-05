package com.pm.bookmyshow.service;

import com.pm.bookmyshow.DTO.EventRequestDTO;
import com.pm.bookmyshow.DTO.EventResponseDTO;
import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.Exceptions.EventNotFoundException;
import com.pm.bookmyshow.Exceptions.PageNotFoundException;
import com.pm.bookmyshow.Exceptions.UserNotFoundException;
import com.pm.bookmyshow.model.Event;
import com.pm.bookmyshow.model.Registration;
import com.pm.bookmyshow.model.User;
import com.pm.bookmyshow.repository.EventRepository;
import com.pm.bookmyshow.repository.RegistrationRepository;
import com.pm.bookmyshow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventService {
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final RegistrationRepository registrationRepository;

    @Transactional
    public EventResponseDTO createEvent(EventRequestDTO event, UUID organizerId) {

        User organizer = userRepository.findUserByUserId(organizerId);
        if (organizer == null) {
            throw new UserNotFoundException("User Not Found");
        }

        Event ev = new Event();
        List<Registration> registrations = new ArrayList<>();
        ev.setTitle(event.getTitle());
        ev.setCapacity(event.getCapacity());
        ev.setEventDate(event.getEventDate());
        ev.setDescription(event.getDescription());
        ev.setLocation(event.getLocation());

        ev.setOrganizer(organizer);

        ev.setRegistrations(registrations);

        eventRepository.save(ev);
        return toEventResponseDTO(ev);
    }

    public Page<EventResponseDTO> getAllEvents(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);

        Page<Event> paged = eventRepository.findAll(pageable);

        if (paged.isEmpty()) {
            throw new PageNotFoundException("Page Not Found");
        }
        return paged.map(this::toEventResponseDTO);
    }
    @Cacheable(value = "events", key = "#eventId")
    public EventResponseDTO getSpecificEvent(Long eventId) {
        Event event = eventRepository.findEventById(eventId);

        if (event == null) {
            throw new EventNotFoundException("Event not Found");
        }

        return toEventResponseDTO(event);
    }

    @Transactional
    @CacheEvict(value = "events", key = "#eventId")
    public EventResponseDTO updateEvent(Long eventId, EventRequestDTO request, UUID callerId) {
        Event event = requireOwnedEvent(eventId, callerId);

        if (request.getCapacity() != null && request.getCapacity() < confirmedCount(event)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "capacity cannot be less than booked seats");
        }

        if (request.getTitle() != null) {
            event.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            event.setDescription(request.getDescription());
        }
        if (request.getEventDate() != null) {
            event.setEventDate(request.getEventDate());
        }
        if (request.getLocation() != null) {
            event.setLocation(request.getLocation());
        }
        if (request.getCapacity() != null) {
            event.setCapacity(request.getCapacity());
        }

        eventRepository.save(event);
        return toEventResponseDTO(event);
    }

    @Transactional
    @CacheEvict(value = "events", key = "#eventId")
    public void deleteEvent(Long eventId, UUID callerId) {
        Event event = requireOwnedEvent(eventId, callerId);
        registrationRepository.deleteByEvent(event);
        eventRepository.delete(event);
    }

    private Event requireOwnedEvent(Long eventId, UUID callerId) {
        Event event = eventRepository.findEventById(eventId);
        if (event == null) {
            throw new EventNotFoundException("Event not Found");
        }
        if (callerId == null || event.getOrganizer() == null
                || !callerId.equals(event.getOrganizer().getUserId())) {
            throw new EventNotFoundException("Event not Found");
        }
        return event;
    }

    private int confirmedCount(Event event) {
        if (event.getRegistrations() == null) {
            return 0;
        }
        return (int) event.getRegistrations().stream()
                .filter(r -> r.getStatus() == RegistrationStatus.CONFIRMED)
                .count();
    }

    public EventResponseDTO toEventResponseDTO(Event event) {
        int capacity = event.getCapacity() == null ? 0 : event.getCapacity();
        int confirmed = confirmedCount(event);

        return new EventResponseDTO(
                event.getId(), event.getTitle(), event.getOrganizer().getUserId(), event.getEventDate(),
                event.getDescription(), event.getLocation(), capacity,
                confirmed,             // seatsBooked = seats sold right now
                capacity - confirmed   // seatsLeft
        );
    }
}
