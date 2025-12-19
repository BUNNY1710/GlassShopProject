package com.glassshop.ai.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.glassshop.ai.dto.LoginRequest;
import com.glassshop.ai.entity.User;
import com.glassshop.ai.repository.UserRepository;
import com.glassshop.ai.security.JwtUtil;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "http://localhost:3000")
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;   // ✅ FIX

    /* ===============================
       REGISTER USER
       =============================== */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {

        if (userRepository.findByUserName(user.getUserName()).isPresent()) {
            return ResponseEntity.badRequest().body("Username already exists");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole("ADMIN");

        userRepository.save(user);
        return ResponseEntity.ok("User registered successfully");
    }

    /* ===============================
       LOGIN USER
       =============================== */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {

        User user = userRepository
                .findByUserName(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid credentials");
        }

        // ✅ CORRECT WAY (NON-STATIC)
        String token = jwtUtil.generateToken(
                user.getUserName(),
                user.getRole()
        );

        return ResponseEntity.ok(Map.of("token", token));
    }
}
