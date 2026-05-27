package com.taskmanager.controller;

import com.taskmanager.dto.AuthResponse;
import com.taskmanager.dto.LoginRequest;
import com.taskmanager.dto.RegisterRequest;
import com.taskmanager.model.User;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.security.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    private BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        // Sprawdź czy użytkownik już istnieje
        if (userRepository.existsByUsername(request.getUsername())) {
            Map<String, String> response = new HashMap<>();
            response.put("error", "Nazwa użytkownika już istnieje");
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            Map<String, String> response = new HashMap<>();
            response.put("error", "Email już istnieje");
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }

        // Zakoduj hasło i zapisz użytkownika
        String encodedPassword = passwordEncoder.encode(request.getPassword());
        User user = new User(request.getUsername(), request.getEmail(), encodedPassword);
        userRepository.save(user);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Użytkownik zarejestrowany pomyślnie");
        response.put("username", user.getUsername());
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }


    @Autowired
    private JwtService jwtService;
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        try {
            // Znajdź użytkownika po nazwie
            User user = userRepository.findByUsername(request.getUsername())
                    .orElseThrow(() -> new RuntimeException("Nieprawidłowa nazwa użytkownika lub hasło"));

            // Sprawdź hasło (używamy BCrypt, nie passwordEncoder)
            if (!BCrypt.checkpw(request.getPassword(), user.getPassword())) {
                throw new RuntimeException("Nieprawidłowa nazwa użytkownika lub hasło");
            }

            // Generuj token JWT
            String token = jwtService.generateToken(user.getUsername());

            return ResponseEntity.ok(new AuthResponse(token, user.getUsername()));
        } catch (Exception e) {
            Map<String, String> response = new HashMap<>();
            response.put("error", e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.UNAUTHORIZED);
        }
    }
}