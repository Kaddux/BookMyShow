package com.pm.bookmyshow.DTO;

import com.pm.bookmyshow.Enum.RegistrationStatus;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegistrationResponseDTO {
    Long id;
    Long eventId;
    RegistrationStatus registrationStatus;
}
