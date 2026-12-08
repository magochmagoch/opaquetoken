package org.example.opaquetoken.controller;

import org.example.opaquetoken.model.AuthToken;
import org.example.opaquetoken.model.User;
import org.example.opaquetoken.repository.AuthTokenRepository;
import org.example.opaquetoken.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

@Controller
public class LoginController {

    private final UserRepository userRepository;
    private final AuthTokenRepository tokenRepository;

    @Autowired
    public LoginController(UserRepository userRepository,
                           AuthTokenRepository tokenRepository) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
    }

    @GetMapping("/")
    public String home() {
        return "home";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    @ResponseBody
    public ResponseEntity<?> doLogin(@RequestParam String username,
                                     @RequestParam String password) {
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null || !user.getPassword().equals(password)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Incorrect login or password"));
        }
        String token = UUID.randomUUID().toString();
        Instant expiresAt = Instant.now().plus(10, ChronoUnit.MINUTES);
        tokenRepository.save(new AuthToken(token, user, expiresAt));
        return ResponseEntity.ok(Map.of("token", token));
    }

    @GetMapping("/me")
    @ResponseBody
    public ResponseEntity<?> me(
            @RequestHeader(value = "Authorization",
                    required = false) String authHeader) {
        String token = extractBearerToken(authHeader);
        if (token == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        AuthToken authToken = tokenRepository.findByToken(token).orElse(null);
        if (authToken == null || authToken.getExpiresAt().isBefore(Instant.now())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(Map.of(
                "username", authToken.getUser().getUsername(),
                "token", authToken.getToken()
        ));
    }

    @PostMapping("/logout")
    @ResponseBody
    public ResponseEntity<?> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        String token = extractBearerToken(authHeader);
        if (token != null) {
            tokenRepository.deleteByToken(token);
        }
        return ResponseEntity.ok().build();
    }

    private String extractBearerToken(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        return null;
    }
}