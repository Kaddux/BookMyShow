package com.pm.bookmyshow.service;
//Search for User
//Create a user

import com.pm.bookmyshow.DTO.LoginRequestDTO;
import com.pm.bookmyshow.DTO.UserRequestDTO;
import com.pm.bookmyshow.DTO.UserResponseDTO;
import com.pm.bookmyshow.Exceptions.UserAlreadyExistsException;
import com.pm.bookmyshow.Exceptions.UserNotFoundException;
import com.pm.bookmyshow.model.Event;
import com.pm.bookmyshow.model.User;
import com.pm.bookmyshow.repository.EventRepository;
import com.pm.bookmyshow.repository.RegistrationRepository;
import com.pm.bookmyshow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;


    @Transactional
    public UserResponseDTO createUser(UserRequestDTO userRequestDTO){
        if(userRepository.existsByEmail(userRequestDTO.getEmail())){
            throw new UserAlreadyExistsException("User already exists");
        }
        User user = new User(
                null,
                userRequestDTO.getEmail(),
                userRequestDTO.getPassword(),
                userRequestDTO.getName()
        );
        User saved = userRepository.save(user);
        return toUserResponseDTO(saved);
    }


    public UserResponseDTO login(LoginRequestDTO loginRequestDTO){
        User user = userRepository.findByEmail(loginRequestDTO.getEmail());

        if(user == null || !user.getPassword().equals(loginRequestDTO.getPassword())){
            throw new UserNotFoundException("Invalid email or password");
        }

        return toUserResponseDTO(user);
    }

    @Transactional
    public void deleteUser(String email){
        User user = userRepository.findByEmail(email);

        if(user == null){
            throw new UserNotFoundException("User not found");
        }

        registrationRepository.deleteByUser(user);

        for (Event event : eventRepository.findByOrganizer(user)) {
            event.setOrganizer(null);
        }

        userRepository.delete(user);
    }

    private UserResponseDTO toUserResponseDTO(User user){
        return new UserResponseDTO(
                user.getEmail(),
                user.getName(),
                user.getUserId()
        );
    }
}
