package app.controller;

import app.dto.*;
import app.exception.NotFoundException;
import app.model.User;
import app.repository.UserRepository;
import app.security.JwtService;
import app.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
public class AuthController {
    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final UserService userService;

    public AuthController(UserRepository users, PasswordEncoder encoder, JwtService jwt, UserService userService) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.userService = userService;
    }

    @Operation(summary = "Log in and get a token", description = "Demo users: admin, manager, staff, priya. Password: Password@123")
    @SecurityRequirements
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest r) {
        User u = users.findByUsernameIgnoreCase(r.username().trim())
                .filter(User::isEnabled)
                .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
                .orElseThrow(() -> {
                    log.warn("Failed login for username '{}'", r.username());
                    return new BadCredentialsException("Invalid username or password");
                });
        List<String> roles = u.getRoles().stream().map(x -> x.getName()).sorted().toList();
        log.info("User '{}' logged in", u.getUsername());
        return new LoginResponse(jwt.create(u.getUsername(), roles), "Bearer", jwt.expirySeconds(),
                u.getUsername(), u.getFullName(), roles);
    }

    @Operation(summary = "Create a STAFF account")
    @SecurityRequirements
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest r) {
        UserResponse created = userService.register(r);
        return ResponseEntity.created(URI.create("/api/users/" + created.id())).body(created);
    }

    @Operation(summary = "Who am I? Returns the logged-in user")
    @GetMapping("/me")
    public UserResponse me(Authentication auth) {
        User u = users.findByUsername(auth.getName()).orElseThrow(() -> new NotFoundException("User", auth.getName()));
        return UserResponse.of(u);
    }
}
