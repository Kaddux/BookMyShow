package com.pm.bookmyshow.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
public class UserResponseDTO {
    String email;
    String name;
    UUID userId;

    public UserResponseDTO(String email, String name) {
        this.email = email;
        this.name = name;
    }
}
