package com.contentagg.telegram.service;

import it.tdlight.client.SimpleTelegramClient;
import it.tdlight.jni.TdApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Service for managing Telegram authentication state.
 * Provides methods to check status and submit auth credentials.
 */
@Service
public class TelegramAuthService {

    private static final Logger log = LoggerFactory.getLogger(TelegramAuthService.class);

    private final SimpleTelegramClient client;
    private final AtomicReference<String> currentState = new AtomicReference<>("UNKNOWN");
    private final AtomicReference<String> pendingCodeHint = new AtomicReference<>("");

    public TelegramAuthService(SimpleTelegramClient client) {
        this.client = client;

        // Register handler to track auth state changes
        client.addUpdateHandler(TdApi.UpdateAuthorizationState.class, this::handleAuthStateUpdate);
    }

    private void handleAuthStateUpdate(TdApi.UpdateAuthorizationState update) {
        TdApi.AuthorizationState state = update.authorizationState;

        if (state instanceof TdApi.AuthorizationStateReady) {
            currentState.set("READY");
            log.info("Telegram authentication successful - READY");
        } else if (state instanceof TdApi.AuthorizationStateWaitPhoneNumber) {
            currentState.set("WAIT_PHONE_NUMBER");
            log.info("Waiting for phone number...");
        } else if (state instanceof TdApi.AuthorizationStateWaitCode waitCode) {
            currentState.set("WAIT_CODE");
            String hint = waitCode.codeInfo.type.toString();
            pendingCodeHint.set(hint);
            log.info("Waiting for code. Type: {}", hint);
        } else if (state instanceof TdApi.AuthorizationStateWaitPassword waitPassword) {
            currentState.set("WAIT_PASSWORD");
            pendingCodeHint.set(waitPassword.passwordHint);
            log.info("Waiting for 2FA password. Hint: {}", waitPassword.passwordHint);
        } else if (state instanceof TdApi.AuthorizationStateClosing) {
            currentState.set("CLOSING");
            log.info("Client closing...");
        } else if (state instanceof TdApi.AuthorizationStateClosed) {
            currentState.set("CLOSED");
            log.info("Client closed");
        } else if (state instanceof TdApi.AuthorizationStateLoggingOut) {
            currentState.set("LOGGING_OUT");
            log.info("Logging out...");
        } else {
            currentState.set(state.getClass().getSimpleName().replace("AuthorizationState", ""));
            log.info("Auth state: {}", currentState.get());
        }
    }

    /**
     * Get current authentication status.
     */
    public Map<String, Object> getAuthStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("state", currentState.get());
        status.put("authenticated", "READY".equals(currentState.get()));

        String hint = pendingCodeHint.get();
        if (!hint.isEmpty()) {
            status.put("hint", hint);
        }

        // Add instructions based on state
        String instructions = switch (currentState.get()) {
            case "WAIT_CODE" -> "Please submit the authentication code sent to your Telegram app or SMS using POST /api/v1/auth/code";
            case "WAIT_PASSWORD" -> "Please submit your 2FA password using POST /api/v1/auth/password";
            case "READY" -> "Authentication complete. Parser is operational.";
            case "WAIT_PHONE_NUMBER" -> "Phone number not configured. Set TELEGRAM_PHONE_NUMBER environment variable.";
            default -> "Current state: " + currentState.get();
        };
        status.put("instructions", instructions);

        return status;
    }

    /**
     * Submit authentication code.
     *
     * @param code the authentication code
     * @return true if code was submitted successfully
     */
    public boolean submitCode(String code) {
        if (!"WAIT_CODE".equals(currentState.get())) {
            log.warn("Cannot submit code - not in WAIT_CODE state. Current: {}", currentState.get());
            return false;
        }

        try {
            TdApi.CheckAuthenticationCode request = new TdApi.CheckAuthenticationCode(code);
            CompletableFuture<TdApi.Object> future = new CompletableFuture<>();

            client.send(request, result -> {
                if (result.isError()) {
                    log.error("Code check failed: {}", result.getError().message);
                    future.completeExceptionally(new RuntimeException(result.getError().message));
                } else {
                    log.info("Code accepted");
                    future.complete(result.get());
                }
            });

            // Wait for result with timeout
            future.get(30, TimeUnit.SECONDS);
            return true;

        } catch (Exception e) {
            log.error("Failed to submit code: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Submit 2FA password.
     *
     * @param password the 2FA password
     * @return true if password was submitted successfully
     */
    public boolean submitPassword(String password) {
        if (!"WAIT_PASSWORD".equals(currentState.get())) {
            log.warn("Cannot submit password - not in WAIT_PASSWORD state. Current: {}", currentState.get());
            return false;
        }

        try {
            TdApi.CheckAuthenticationPassword request = new TdApi.CheckAuthenticationPassword(password);
            CompletableFuture<TdApi.Object> future = new CompletableFuture<>();

            client.send(request, result -> {
                if (result.isError()) {
                    log.error("Password check failed: {}", result.getError().message);
                    future.completeExceptionally(new RuntimeException(result.getError().message));
                } else {
                    log.info("Password accepted");
                    future.complete(result.get());
                }
            });

            // Wait for result with timeout
            future.get(30, TimeUnit.SECONDS);
            return true;

        } catch (Exception e) {
            log.error("Failed to submit password: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Logout from Telegram.
     */
    public void logout() {
        try {
            client.send(new TdApi.LogOut(), result -> {
                if (result.isError()) {
                    log.error("Logout failed: {}", result.getError().message);
                } else {
                    log.info("Logout successful");
                }
            });
        } catch (Exception e) {
            log.error("Failed to logout: {}", e.getMessage());
        }
    }

    /**
     * Check if authenticated and ready.
     */
    public boolean isAuthenticated() {
        return "READY".equals(currentState.get());
    }
}
