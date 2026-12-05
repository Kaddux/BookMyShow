package com.pm.bookmyshow.DTO;

import com.pm.bookmyshow.model.User;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
public class EventResponseDTO {
    Long id;
    String description;
    LocalDateTime date;
    String title;
    String location;
    Integer capacity;
    User  organizer;
    Integer seatsLeft;
    Integer seatsBooked;

    public EventResponseDTO(Long id, String title, User organizer, LocalDateTime eventDate,
                            String description, String location, Integer capacity, Integer seatsBooked, Integer seatsLeft) {
        this.id = id;
        this.title = title;
        this.organizer = organizer;
        this.date = eventDate;
        this.description = description;
        this.location = location;
        this.capacity = capacity;
        this.seatsLeft = seatsLeft;
        this.seatsBooked = seatsBooked;
    }
}
