package com.pm.bookmyshow.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AuthResponseDTO {
    private final String token;
    private final long expiresIn;
    private final UserResponseDTO user;
}
