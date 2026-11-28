package com.pm.bookmyshow.controller;


import com.pm.bookmyshow.DTO.LoginRequestDTO;
import com.pm.bookmyshow.DTO.UserRequestDTO;
import com.pm.bookmyshow.DTO.UserResponseDTO;
import com.pm.bookmyshow.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;


    @PostMapping
    ResponseEntity<UserResponseDTO> createNewUser(@RequestBody UserRequestDTO userRequestDTO){
        UserResponseDTO user = userService.createUser(userRequestDTO);

        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }

    @PostMapping("/login")
    ResponseEntity<UserResponseDTO> login(@RequestBody LoginRequestDTO loginRequestDTO){
        UserResponseDTO user = userService.login(loginRequestDTO);

        return ResponseEntity.ok().body(user);
    }

    @DeleteMapping
    ResponseEntity<Void> deleteUser(@RequestBody String email){
        String normalizedEmail = email == null ? "" : email.trim().replaceAll("^\"|\"$", "");
        userService.deleteUser(normalizedEmail);

        return ResponseEntity.noContent().build();
    }
}
