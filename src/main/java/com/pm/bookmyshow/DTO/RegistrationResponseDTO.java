package com.pm.bookmyshow.DTO;

import com.pm.bookmyshow.Enum.RegistrationStatus;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class RegistrationResponseDTO {
    Long id;
    UUID userId;
    Long eventId;
    RegistrationStatus registrationStatus;
}
