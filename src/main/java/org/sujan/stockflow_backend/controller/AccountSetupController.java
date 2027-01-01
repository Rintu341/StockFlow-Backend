package org.sujan.stockflow_backend.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.sujan.stockflow_backend.dto.ForgotPasswordRequest;
import org.sujan.stockflow_backend.dto.MessageResponse;
import org.sujan.stockflow_backend.dto.SetPasswordRequest;
import org.sujan.stockflow_backend.service.AccountRecoveryService;

/** PUBLIC endpoints (no login). They must be listed as permitAll in SecurityConfig. */
@RestController
@RequestMapping("api/auth")
public class AccountSetupController {

    private final AccountRecoveryService recoveryService;

    public AccountSetupController(AccountRecoveryService recoveryService) {
        this.recoveryService = recoveryService;
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<MessageResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest http) {
        recoveryService.forgotPassword(request.email(), http.getRemoteAddr());
        // Same answer for every email, on purpose
        return ResponseEntity.accepted()
                .body(new MessageResponse("If this email can be reset, we have sent a code."));
    }

    @PostMapping("/set-password")
    public ResponseEntity<Void> setPassword(
            @Valid @RequestBody SetPasswordRequest request,
            HttpServletRequest http) {
        recoveryService.setPassword(request.email(), request.code(), request.newPassword(),
                http.getRemoteAddr());
        return ResponseEntity.noContent().build();
    }
}
