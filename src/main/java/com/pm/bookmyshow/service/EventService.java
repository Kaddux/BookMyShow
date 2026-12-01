package com.pm.bookmyshow.service;

import com.pm.bookmyshow.DTO.EventRequestDTO;
import com.pm.bookmyshow.DTO.EventResponseDTO;
import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.Exceptions.EventNotFoundException;
import com.pm.bookmyshow.Exceptions.PageNotFoundException;
import com.pm.bookmyshow.model.Event;
import com.pm.bookmyshow.model.Registration;
import com.pm.bookmyshow.repository.EventRepository;
import com.pm.bookmyshow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventService {
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    @Transactional
    public EventResponseDTO createEvent(EventRequestDTO event){
        Event ev = new Event();
        List<Registration> registrations = new ArrayList<>();
        ev.setTitle(event.getTitle());
        ev.setCapacity(event.getCapacity());
        ev.setEventDate(event.getEventDate());
        ev.setDescription(event.getDescription());
        ev.setLocation(event.getLocation());
        if (event.getOrganizer() != null && event.getOrganizer().getUserId() != null) {
            ev.setOrganizer(userRepository.getReferenceById(event.getOrganizer().getUserId()));
        }
        ev.setRegistrations(registrations);

        eventRepository.save(ev);
        return toEventResponseDTO(ev);
    }
    public Page<EventResponseDTO> getAllEvents(int page, int size){
        Pageable pageable = PageRequest.of(page, size);

        Page<Event> paged = eventRepository.findAll(pageable);

        if(paged.isEmpty()){
            throw new PageNotFoundException("Page Not Found");
        }
        return paged.map(this::toEventResponseDTO);
    }
    public EventResponseDTO getSpecificEvent(Long eventId){
        Event event = eventRepository.findEventById(eventId);

        if(event == null){
            throw new EventNotFoundException("Event not Found");
        }

        return toEventResponseDTO(event);
    }

//    @Transactional
//    public void deleteEvent(Long eventId){
//        eventRepository.findEventById(eventId);
//    }

    public EventResponseDTO toEventResponseDTO(Event event){
        return new EventResponseDTO(
                event.getId(),
                event.getTitle(),
                event.getOrganizer(),
                event.getEventDate(),
                event.getDescription(),
                event.getLocation(),
                event.getCapacity(),
                event.getRegistrations().size(),
                (int) (event.getCapacity() - event.getRegistrations()
                                        .stream()
                                        .filter(r -> r.getStatus() == RegistrationStatus.CONFIRMED)
                                        .count())
        );
    }

}
