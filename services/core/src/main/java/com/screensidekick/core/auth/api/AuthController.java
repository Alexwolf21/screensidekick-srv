package com.screensidekick.core.auth.api;

import com.screensidekick.core.auth.dto.AuthResponse;
import com.screensidekick.core.auth.dto.LoginRequest;
import com.screensidekick.core.auth.dto.RegisterRequest;
import com.screensidekick.core.auth.dto.UserProfileDto;
import com.screensidekick.core.auth.security.AuthenticatedUser;
import com.screensidekick.core.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "User registration, JWT login, and profile")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new user", description = "Creates a user account and returns a JWT access token.")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Login", description = "Authenticates with email and password and returns a JWT access token.")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    @Operation(
            summary = "Get current user",
            description = "Returns the authenticated user's profile.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    public UserProfileDto me(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return new UserProfileDto(currentUser.id(), currentUser.email(), currentUser.username());
    }
}
