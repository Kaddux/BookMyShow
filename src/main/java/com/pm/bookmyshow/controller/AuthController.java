package com.pm.bookmyshow.controller;

import com.pm.bookmyshow.DTO.AuthResponseDTO;
import com.pm.bookmyshow.DTO.LoginRequestDTO;
import com.pm.bookmyshow.DTO.UserRequestDTO;
import com.pm.bookmyshow.DTO.UserResponseDTO;
import com.pm.bookmyshow.Exceptions.UserAlreadyExistsException;
import com.pm.bookmyshow.model.User;
import com.pm.bookmyshow.repository.UserRepository;
import com.pm.bookmyshow.security.AppUserPrincipal;
import com.pm.bookmyshow.service.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
// CHANGED: API is served under /auth (no /api prefix).
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @PostMapping("/login")
    public AuthResponseDTO login(@RequestBody LoginRequestDTO request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );
        AppUserPrincipal principal = (AppUserPrincipal) authentication.getPrincipal();
        return authResponse(principal);
    }

    @PostMapping("/signup")
    public ResponseEntity<AuthResponseDTO> signup(@RequestBody UserRequestDTO request) {
        String email = requireText(request.getEmail(), "Email");
        String name = requireText(request.getName(), "Name");
        String password = request.getPassword();
        if (password == null || password.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is required");
        }

        if (userRepository.existsByEmail(email)) {
            throw new UserAlreadyExistsException("Email already registered");
        }

        User user = new User(null, email, passwordEncoder.encode(password), name);
        User saved;
        try {
            saved = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // The unique index lost a race with a concurrent signup.
            throw new UserAlreadyExistsException("Email already registered");
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authResponse(new AppUserPrincipal(saved)));
    }

    private AuthResponseDTO authResponse(AppUserPrincipal principal) {
        String token = jwtService.generateToken(principal.getUserId().toString());
        UserResponseDTO user = new UserResponseDTO(
                principal.getEmail(),
                principal.getName()
        );
        return new AuthResponseDTO(token, jwtService.getExpirationSeconds(), user);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required");
        }
        return value.trim();
    }
}
