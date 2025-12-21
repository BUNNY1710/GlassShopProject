package com.glassshop.ai.controller;

import java.util.Map;
import java.util.Set;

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
    private JwtUtil jwtUtil;

    // ✅ Allowed roles (SECURITY)
    private static final Set<String> ALLOWED_ROLES =
            Set.of("ADMIN", "STAFF");

    /* ===============================
       REGISTER USER
       =============================== */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {

        if (userRepository.findByUserName(user.getUserName()).isPresent()) {
            return ResponseEntity
                    .badRequest()
                    .body("Username already exists");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));

        // ✅ Default role = STAFF
        if (user.getRole() == null || user.getRole().isBlank()) {
            user.setRole("STAFF");
        }

        // ✅ SECURITY: validate role
        if (!ALLOWED_ROLES.contains(user.getRole().toUpperCase())) {
            return ResponseEntity
                    .badRequest()
                    .body("Invalid role selected");
        }

        user.setRole(user.getRole().toUpperCase());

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
                .orElse(null);

        if (user == null ||
            !passwordEncoder.matches(
                request.getPassword(),
                user.getPassword()
            )) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid username or password");
        }

        String token = jwtUtil.generateToken(
                user.getUserName(),
                user.getRole()
        );

        // ✅ RETURN TOKEN + ROLE
        return ResponseEntity.ok(
                Map.of(
                        "token", token,
                        "role", user.getRole()
                )
        );
    }

}
