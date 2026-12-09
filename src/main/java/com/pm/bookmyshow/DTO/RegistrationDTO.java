package com.pm.bookmyshow.DTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegistrationDTO {
    @NotNull
    @Positive
    private Long event_id;

    private int totalRegistrations;
}
