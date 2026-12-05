package com.pm.bookmyshow.service;

import com.pm.bookmyshow.DTO.UserResponseDTO;
import com.pm.bookmyshow.Exceptions.UserNotFoundException;
import com.pm.bookmyshow.model.Event;
import com.pm.bookmyshow.model.User;
import com.pm.bookmyshow.repository.EventRepository;
import com.pm.bookmyshow.repository.RegistrationRepository;
import com.pm.bookmyshow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;


    @Transactional(readOnly = true)
    public UserResponseDTO getUser(UUID userId) {
        User user = userRepository.findUserByUserId(userId);
        if (user == null) {
            throw new UserNotFoundException("User not found");
        }
        return touserResponseDTO(user);
    }


    @Transactional
    public void deleteUser(String email) {
        User user = userRepository.findByEmail(email);

        if (user == null) {
            throw new UserNotFoundException("User not found");
        }

        registrationRepository.deleteByUser(user);

        for (Event event : eventRepository.findByOrganizer(user)) {
            event.setOrganizer(null);
        }

        userRepository.delete(user);
    }

    private UserResponseDTO touserResponseDTO(User user){
        return new UserResponseDTO(
                user.getEmail(),
                user.getName(),
                user.getUserId()
        );
    }

}
