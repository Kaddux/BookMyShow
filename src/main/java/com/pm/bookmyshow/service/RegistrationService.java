package com.pm.bookmyshow.service;


import com.pm.bookmyshow.DTO.RegistrationDTO;
import com.pm.bookmyshow.DTO.RegistrationResponseDTO;
import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.Exceptions.*;
import com.pm.bookmyshow.model.Event;
import com.pm.bookmyshow.model.Registration;
import com.pm.bookmyshow.model.User;
import com.pm.bookmyshow.repository.EventRepository;
import com.pm.bookmyshow.repository.RegistrationRepository;
import com.pm.bookmyshow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationService {
    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    //@Caching(evict = {
    //            @CacheEvict(cacheNames = "events", allEntries = true),
    //            @CacheEvict(cacheNames = "registrations", key = "#id")
    //    })
    @Transactional
    public RegistrationResponseDTO registerForEvent(RegistrationDTO registrationDTO, UUID userId) {
        Event event = eventRepository.findEventByIdForUpdate(registrationDTO.getEvent_id());
        if (event == null) {
            throw new EventNotFoundException("Event not found");
        }

        User user = userRepository.findUserByUserId(userId);
        if (user == null) {
            throw new UserNotFoundException("User Not Found");
        }

        int remaining = event.getCapacity() - registrationRepository.countRegistrationByEventAndStatus(
                event, RegistrationStatus.CONFIRMED);
        if (remaining <= 0) {
            throw new EventSeatsExhausted("No more seats left");
        }

        List<Registration> existing =
                registrationRepository.findByUserAndEventOrderByRegisteredAtAsc(user, event);

        Registration reactivate = existing.stream()
                .filter(r -> r.getStatus() == RegistrationStatus.CANCELLED)
                .findFirst()
                .orElse(null);

        if (reactivate != null) {
            reactivate.setStatus(RegistrationStatus.CONFIRMED);
            reactivate.setCancelledAt(null);
            return toRegistrationResponseDTO(reactivate);
        }

        Registration registration = new Registration();
        registration.setUser(user);
        registration.setEvent(event);
        registration.setStatus(RegistrationStatus.CONFIRMED);
        registration.setRegisteredAt(LocalDateTime.now());
        registrationRepository.save(registration);

        List<Registration> registrations = event.getRegistrations();
        if (registrations == null) {
            registrations = new ArrayList<>();
        }
        registrations.add(registration);
        event.setRegistrations(registrations);
        eventRepository.save(event);

        return toRegistrationResponseDTO(registration);
    }

    @Cacheable(value = "registrations",key ="#id")
    public RegistrationResponseDTO getRegistrationById(Long id){
        Registration registration = registrationRepository.findRegistrationById(id);
        if(registration == null){
            throw new RegistrationNotFoundException("Registration not Found");
        }
        return toRegistrationResponseDTO(registration);
    }


    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = "events", allEntries = true),
            @CacheEvict(cacheNames = "registrations", key = "#id")
    })
    public void cancelRegistration(Long id, UUID userId) {
        Registration probe = registrationRepository.findById(id).orElse(null);
        if (probe == null || probe.getEvent() == null) {
            throw new RegistrationNotFoundException("Registration not found");
        }
        Long eventId = probe.getEvent().getId();
        eventRepository.findEventByIdForUpdate(eventId);   // lock event

        Registration reg = registrationRepository.findRegistrationByIdAndEventId(id, eventId);
        if (reg == null || userId == null || reg.getUser() == null
                || !userId.equals(reg.getUser().getUserId())) {
            throw new RegistrationNotFoundException("Registration not found");
        }
        if (reg.getStatus() == RegistrationStatus.CONFIRMED) {
            reg.setStatus(RegistrationStatus.CANCELLED);
            reg.setCancelledAt(LocalDateTime.now());
        }
    }

    public Page<RegistrationResponseDTO> getRegistrations(
            UUID userId, RegistrationStatus status, int size, int page) {

        page = Math.max(0, page);
        size = Math.clamp(size, 1, 100);

        org.springframework.data.domain.Pageable pageable = PageRequest.of(page, size);

        Page<Registration> paged = status == null
                ? registrationRepository.getRegistrationByUserUserId(userId, pageable)
                : registrationRepository.getRegistrationByUserUserIdAndStatus(userId, status, pageable);

        if (paged == null) {
            throw new PageNotFoundException("Page Not Found");
        }
        return paged.map(this::toRegistrationResponseDTO);
    }

    private RegistrationResponseDTO toRegistrationResponseDTO(Registration registration) {
        RegistrationResponseDTO dto = new RegistrationResponseDTO();
        dto.setId(registration.getId());
        dto.setEventId(registration.getEvent().getId());
        dto.setRegistrationStatus(registration.getStatus());
        return dto;
    }

}
