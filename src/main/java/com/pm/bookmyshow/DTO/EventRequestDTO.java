package com.pm.bookmyshow.DTO;

import com.pm.bookmyshow.model.User;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class EventRequestDTO {
    String title;
    String description;
    LocalDateTime eventDate;
    String location;
    Integer capacity;
    User organizer;
}
