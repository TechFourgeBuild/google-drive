package com.googledrive.authservice.service;

import com.googledrive.authservice.dto.RegisterRequest;
import com.googledrive.authservice.entity.User;
import com.googledrive.authservice.enums.Role;
import com.googledrive.authservice.exception.DuplicateResourceException;
import com.googledrive.authservice.exception.ResourceNotFoundException;
import com.googledrive.authservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    @Value("${ADMIN_SECRET}")
    private String adminSecret;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public User register(String name, String email, String password, String secretCode) {
        if(userRepository.findByEmail(email).isPresent()) {
            throw new DuplicateResourceException("Email already exist");
        }

        String s = secretCode == null || secretCode.isBlank() || secretCode.isEmpty() ? secretCode = "hfflsdljd" : secretCode;

        User user =User.builder()
                .name(name)
                .email(email)
                .password(passwordEncoder.encode(password))
                .role(s.equals(adminSecret) ? Role.ADMIN: Role.USER)
                .build();

        return userRepository.save(user);
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email).orElseThrow(
                ()-> new ResourceNotFoundException("User","email",email));
    }
}
