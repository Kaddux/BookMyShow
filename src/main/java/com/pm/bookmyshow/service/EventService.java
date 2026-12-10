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
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventService {
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final RegistrationRepository registrationRepository;
    private final CacheManager cacheManager;
    private final com.github.benmanes.caffeine.cache.Cache<String,List<EventResponseDTO>>
            trendCache;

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
        ev.setPrice(event.getPrice());

        ev.setOrganizer(organizer);

        ev.setRegistrations(registrations);

        eventRepository.save(ev);
        evictTrending();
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
    public void deleteEvent(Long eventId, UUID userId) {
        Event event = eventRepository.findEventById(eventId);
        if (event == null) {
            throw new EventNotFoundException("Event not Found");
        }
        if (userId == null || event.getOrganizer() == null
                || !userId.equals(event.getOrganizer().getUserId())) {
            throw new EventNotFoundException("Event not Found");
        }
        registrationRepository.deleteByEvent(event);
        eventRepository.delete(event);
        evictEvent(eventId);
        evictTrending();
    }

    @Cacheable(value = "trendingEvents", sync = true)
    @Transactional(readOnly = true)
    public List<EventResponseDTO> trendingEvents(int size, int page){
        String key = size + "-" + page;

        return trendCache.get(key, k -> {
            Pageable pageable = PageRequest.of(page,size);
            return eventRepository.findTrendingEvents(RegistrationStatus.CONFIRMED,pageable).stream()
                    .map(this::toEventResponseDTO).toList();
        });


    }
    private void evictEvent(Long eventId) {
        if (cacheManager == null) {
            return;
        }
        Cache events = cacheManager.getCache("events");
        if (events != null) {
            events.evict(eventId);
        }
    }
    private void evictTrending() {
        if (cacheManager == null) {
            return;
        }
        Cache trending = cacheManager.getCache("trendingEvents");
        if (trending != null) {
            trending.clear();
        }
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
        int seatsLeft = Math.max(0, capacity - confirmed);

        return new EventResponseDTO(
                event.getId(), event.getTitle(), event.getEventDate(),
                event.getDescription(), event.getLocation(),event.getPrice(), capacity,
                confirmed,
                seatsLeft
        );
    }
}
