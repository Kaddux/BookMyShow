package com.pm.bookmyshow.controller;

import com.pm.bookmyshow.DTO.UserResponseDTO;
import com.pm.bookmyshow.security.AppUserPrincipal;
import com.pm.bookmyshow.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    ResponseEntity<UserResponseDTO> getCurrentUser(@AuthenticationPrincipal AppUserPrincipal me) {
        return ResponseEntity.ok(userService.getUser(me.getUserId()));
    }

    @DeleteMapping("/me")
    ResponseEntity<Void> deleteCurrentUser(@AuthenticationPrincipal AppUserPrincipal me) {
        userService.deleteUser(me.getEmail());
        return ResponseEntity.noContent().build();
    }
}
