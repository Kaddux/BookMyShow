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
    Integer seatsLeft;
    Integer seatsBooked;
    Integer price;

    public EventResponseDTO(Long id, String title, LocalDateTime eventDate,
                            String description, String location, Integer price,Integer capacity, Integer seatsBooked, Integer seatsLeft) {
        this.id = id;
        this.title = title;
        this.date = eventDate;
        this.description = description;
        this.location = location;
        this.capacity = capacity;
        this.seatsLeft = seatsLeft;
        this.seatsBooked = seatsBooked;
        this.price = price;
    }
}
