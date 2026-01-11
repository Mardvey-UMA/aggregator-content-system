package com.contentagg.telegram.api;

import com.contentagg.telegram.service.TelegramAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API for Telegram authentication management.
 * Used for initial setup and re-authentication when needed.
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Telegram authentication management")
public class TelegramAuthController {

    private final TelegramAuthService authService;

    public TelegramAuthController(TelegramAuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/status")
    @Operation(summary = "Get authentication status", description = "Returns current Telegram authentication state")
    public ResponseEntity<Map<String, Object>> getStatus() {
        return ResponseEntity.ok(authService.getAuthStatus());
    }

    @PostMapping("/code")
    @Operation(summary = "Submit authentication code", description = "Submit the code received via Telegram/SMS")
    public ResponseEntity<Map<String, Object>> submitCode(
            @Parameter(description = "Authentication code from Telegram")
            @RequestBody CodeRequest request) {

        boolean success = authService.submitCode(request.code());

        if (success) {
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "Authentication code accepted"
            ));
        } else {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", "error",
                    "message", "Invalid code or wrong state"
            ));
        }
    }

    @PostMapping("/password")
    @Operation(summary = "Submit 2FA password", description = "Submit two-factor authentication password if enabled")
    public ResponseEntity<Map<String, Object>> submitPassword(
            @Parameter(description = "Two-factor authentication password")
            @RequestBody PasswordRequest request) {

        boolean success = authService.submitPassword(request.password());

        if (success) {
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "message", "Password accepted"
            ));
        } else {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", "error",
                    "message", "Invalid password or wrong state"
            ));
        }
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout from Telegram", description = "Logout and clear session data")
    public ResponseEntity<Map<String, Object>> logout() {
        authService.logout();
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Logged out successfully"
        ));
    }

    public record CodeRequest(String code) {}
    public record PasswordRequest(String password) {}
}
