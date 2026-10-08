// Exposes versioned user resources through validated HTTP request and response DTOs.
package ci.architectjuniors.kobapay.user.controller;

// Uses the registration result expected by API clients.
import ci.architectjuniors.kobapay.user.dto.CreatedUserResponse;
// Uses the validated registration body.
import ci.architectjuniors.kobapay.user.dto.CreateUserRequest;
// Uses the profile response DTO.
import ci.architectjuniors.kobapay.user.dto.UserResponse;
// Delegates profile behavior to the user application service.
import ci.architectjuniors.kobapay.user.service.UserService;
// Validates request-body fields before service invocation.
import jakarta.validation.Valid;
// Builds a Location header for newly created resources.
import java.net.URI;
// Uses UUIDs for user resource routes.
import java.util.UUID;
// Documents user endpoints in generated OpenAPI.
import io.swagger.v3.oas.annotations.Operation;
// Groups routes by the user domain in Swagger UI.
import io.swagger.v3.oas.annotations.tags.Tag;
// Returns explicit HTTP status and headers.
import org.springframework.http.ResponseEntity;
// Maps versioned REST routes.
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Provides profile registration and retrieval without exposing user entities. */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Profile registration and lookup")
public class UserController {
    // Coordinates registration and read operations outside the HTTP adapter.
    private final UserService userService;

    /** Receives the user application service through constructor injection. */
    public UserController(UserService userService) {
        // Retains the single user-domain entry point for route handling.
        this.userService = userService;
    }

    /** Creates a profile and its wallet atomically and returns HTTP 201. */
    @PostMapping
    @Operation(summary = "Register a user", description = "Creates a profile and its zero-balance XOF wallet atomically.")
    public ResponseEntity<CreatedUserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        // Delegates input validation rules and transactional creation to the user service.
        CreatedUserResponse created = userService.create(request);
        // Identifies the created profile in the Location response header.
        URI location = URI.create("/api/v1/users/" + created.userId());
        // Returns both resource identifiers with the required Created status.
        return ResponseEntity.created(location).body(created);
    }

    /** Retrieves one profile as a DTO or returns HTTP 404 for an unknown id. */
    @GetMapping("/{userId}")
    @Operation(summary = "Get a user", description = "Returns the public profile fields for one registered user.")
    public UserResponse get(@PathVariable UUID userId) {
        // Keeps HTTP concerns limited to binding the path id and returning its DTO.
        return userService.get(userId);
    }
}
