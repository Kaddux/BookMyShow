package com.pm.bookmyshow.service;


import com.pm.bookmyshow.DTO.EventResponseDTO;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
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

    @Transactional
    public RegistrationResponseDTO registerForEvent(RegistrationDTO registrationDTO){
        Event event = eventRepository.findEventByIdForUpdate(registrationDTO.getEvent_id()); //with pessimistic lock
        if(event == null){
            throw new EventNotFoundException("Event not found");
        }

        User user = userRepository.findUserByUserId((registrationDTO.getUser_id()));
        if(user == null){
            throw new UserNotFoundException("User Not Found");
        }


        int remaining =  event.getCapacity() - registrationRepository.countRegistrationByEventAndStatus
                (event,RegistrationStatus.CONFIRMED);

        if(remaining <= 0){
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
    //GET /api/registrations?userId={id}

    @Transactional
    public void cancelRegistration(Long id, UUID userId, Long eventId) {
        Event event = eventRepository.findEventByIdForUpdate(eventId);   // lock event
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
    public Page<RegistrationResponseDTO> getAllCancelledRegistrations(UUID userId, int size, int page){
        User user = userRepository.findUserByUserId(userId);

        page = Math.max(0, page);
        size = Math.clamp(size, 1, 100);

        org.springframework.data.domain.Pageable pageable = PageRequest.of(page,size);

        Page<Registration> paged = registrationRepository
                .getRegistrationByUserAndStatus(user,RegistrationStatus.CANCELLED,pageable);

        if(paged == null){
            throw new PageNotFoundException("Page Not Found");
        }
        return paged.map(this::toRegistrationResponseDTO);
    }

    public Page<RegistrationResponseDTO> getAllUserRegistrations(UUID userId, int size, int page){
        User user = userRepository.findUserByUserId(userId);

        page = Math.max(0, page);
        size = Math.clamp(size, 1, 100);

        org.springframework.data.domain.Pageable pageable = PageRequest.of(page,size);

        Page<Registration> paged = registrationRepository.getRegistrationByUser(user,pageable);

        if(paged == null){
            throw new PageNotFoundException("Page Not Found");
        }
        return paged.map(this::toRegistrationResponseDTO);
    }

    private RegistrationResponseDTO toRegistrationResponseDTO(Registration registration) {
        RegistrationResponseDTO dto = new RegistrationResponseDTO();
        dto.setId(registration.getId());
        dto.setEventId(registration.getEvent().getId());
        dto.setUserId(registration.getUser().getUserId());
        dto.setRegistrationStatus(registration.getStatus());
        return dto;
    }

}
