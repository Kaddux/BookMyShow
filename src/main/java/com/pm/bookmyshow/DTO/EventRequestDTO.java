package com.pm.bookmyshow.DTO;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class EventRequestDTO {
    @NotBlank
    @Size(max = 200)
    private String title;

    @Size(max = 5000)
    private String description;

    @NotNull
    @Future
    private LocalDateTime eventDate;

    @NotBlank
    @Size(max = 200)
    private String location;

    @NotNull
    @Min(1)
    @Max(1_000_000)
    private Integer price;

    @NotNull
    @Min(1)
    @Max(1_000_000)
    private Integer capacity;
}
