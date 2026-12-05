package com.pm.bookmyshow.service;

import com.pm.bookmyshow.model.User;
import com.pm.bookmyshow.repository.UserRepository;
import com.pm.bookmyshow.security.AppUserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String UUID_asString) throws UsernameNotFoundException {
        User user = findUser(UUID_asString);
        if (user == null) {
            throw new UsernameNotFoundException("No user: " + UUID_asString);
        }
        return new AppUserPrincipal(user);
    }

    // Tokens carry a UUID subject; interactive login still submits an email.
    private User findUser(String usernameOrId) {
        UUID userId = parseUuid(usernameOrId);
        return userId != null
                ? userRepository.findUserByUserId(userId)
                : userRepository.findByEmail(usernameOrId);
    }

    private static UUID parseUuid(String value) {
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}