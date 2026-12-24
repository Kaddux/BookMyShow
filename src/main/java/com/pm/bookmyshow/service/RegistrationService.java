package com.pm.bookmyshow.service;


import com.pm.bookmyshow.DTO.AuditLogDTO;
import com.pm.bookmyshow.DTO.NotificationEventDTO;
import com.pm.bookmyshow.DTO.RegistrationDTO;
import com.pm.bookmyshow.DTO.RegistrationResponseDTO;
import com.pm.bookmyshow.Enum.NotificationType;
import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.Exceptions.*;
import com.pm.bookmyshow.kafka.AuditLogProducer;
import com.pm.bookmyshow.kafka.NotificationEventFactory;
import com.pm.bookmyshow.kafka.NotificationProducer;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationService {
    private static final int HOLD_MINUTES = 10;

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final CacheManager cacheManager;
    private final NotificationProducer notificationProducer;
    private final NotificationEventFactory factory;
    private final AuditLogProducer auditLogProducer;
    
    @Transactional
    public RegistrationResponseDTO registerForEvent(RegistrationDTO registrationDTO, UUID userId) {
        Long eventId = registrationDTO.getEvent_id();
        Event event = eventRepository.findEventByIdForUpdate(eventId);
        if (event == null) {
            throw new EventNotFoundException("Event not found");
        }

        User user = userRepository.findUserByUserId(userId);
        if (user == null) {
            throw new UserNotFoundException("User Not Found");
        }

        int remaining = event.getCapacity()
                - registrationRepository.countRegistrationByEventAndStatus(event, RegistrationStatus.CONFIRMED)
                - registrationRepository.countRegistrationByEventAndStatus(event, RegistrationStatus.PENDING);
        if (remaining <= 0) {
            throw new EventSeatsExhausted("No more seats left");
        }

        Registration reactivate = registrationRepository
                .findFirstByUserAndEventAndStatusOrderByRegisteredAtAsc(
                        user, event, RegistrationStatus.CANCELLED)
                .orElse(null);


        if (reactivate != null) {
            reactivate.setStatus(RegistrationStatus.PENDING);
            reactivate.setCancelledAt(null);
            reactivate.setRegisteredAt(LocalDateTime.now());
            reactivate.setExpiredAt(LocalDateTime.now().plusMinutes(HOLD_MINUTES));
            reactivate.setHoldId(UUID.randomUUID().toString());
            auditLogProducer.publishAudit(AuditLogDTO.builder()
                    .auditId(UUID.randomUUID())
                    .eventId(reactivate.getEvent().getId())
                    .userId(reactivate.getUser().getUserId())
                    .registrationId(reactivate.getId())
                    .createdAt(LocalDateTime.now())
                    .build());
            evictEvent(eventId);
            evictRegistration(reactivate.getId());
            return toRegistrationResponseDTO(reactivate);
        }

        Registration registration = new Registration();
        registration.setUser(user);
        registration.setEvent(event);
        registration.setStatus(RegistrationStatus.PENDING);
        registration.setRegisteredAt(LocalDateTime.now());
        registration.setExpiredAt(LocalDateTime.now().plusMinutes(HOLD_MINUTES));
        registration.setHoldId(UUID.randomUUID().toString());
        registrationRepository.save(registration);

        List<Registration> registrations = event.getRegistrations();
        if (registrations == null) {
            registrations = new ArrayList<>();
        }
        registrations.add(registration);
        event.setRegistrations(registrations);
        eventRepository.save(event);

        auditLogProducer.publishAudit(AuditLogDTO.builder()
                .auditId(UUID.randomUUID())
                .eventId(registration.getEvent().getId())
                .userId(registration.getUser().getUserId())
                .registrationId(registration.getId())
                .createdAt(LocalDateTime.now())
                .build());

        evictEvent(eventId);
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
    public void cancelRegistration(Long registrationId, UUID userId) {
        Registration registration = registrationRepository.findById(registrationId).orElse(null);
        if (registration == null || registration.getEvent() == null) {
            throw new RegistrationNotFoundException("Registration not found");
        }
        Long eventId = registration.getEvent().getId();
        Event event = eventRepository.findEventByIdForUpdate(eventId);

        Registration reg = registrationRepository.findRegistrationByIdAndEventId(registrationId, eventId);
        if (reg == null || userId == null || reg.getUser() == null
                || !userId.equals(reg.getUser().getUserId())) {
            throw new RegistrationNotFoundException("Registration not found");
        }
        if (reg.getStatus() == RegistrationStatus.CONFIRMED
                || reg.getStatus() == RegistrationStatus.PENDING) {
            reg.setStatus(RegistrationStatus.CANCELLED);
            reg.setCancelledAt(LocalDateTime.now());
            reg.setExpiredAt(null);
            reg.setHoldId(null);
            registrationRepository.save(reg);

            NotificationEventDTO notification = factory.create(NotificationType.REGISTRATION_CANCELLED, eventId,
                    new NotificationEventDTO.NotificationPayload(registrationId, "REGISTRATION CANCELLATION",
                            "Your registration has been cancelled for event " + event.getTitle(),
                            reg.getUser().getEmail(), event.getTitle()
                    ));
            notificationProducer.publish(notification);
            auditLogProducer.publishAudit(AuditLogDTO.builder()
                    .auditId(UUID.randomUUID())
                    .eventId(eventId)
                    .userId(reg.getUser().getUserId())
                    .registrationId(reg.getId())
                    .createdAt(LocalDateTime.now())
                    .build());
        }
        evictEventAndRegistration(eventId, registrationId);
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

    private void evictEventAndRegistration(Long eventId, Long registrationId) {
        evictEvent(eventId);
        evictRegistration(registrationId);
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
//    private void evictTrendingEventsCache(){
//        if (caffeineCacheManager == null) {
//            return;
//        }
//        Cache trending = caffeineCacheManager.getCache("trendingEvents");
//        if(trending != null){
//            trending.clear();
//        }
//    }

    private void evictRegistration(Long registrationId) {
        if (cacheManager == null) {
            return;
        }
        Cache registrations = cacheManager.getCache("registrations");
        if (registrations != null) {
            registrations.evict(registrationId);
        }
    }

    private RegistrationResponseDTO toRegistrationResponseDTO(Registration registration) {
        RegistrationResponseDTO dto = new RegistrationResponseDTO();
        dto.setId(registration.getId());
        dto.setEventId(registration.getEvent().getId());
        dto.setRegistrationStatus(registration.getStatus());
        return dto;
    }

}
