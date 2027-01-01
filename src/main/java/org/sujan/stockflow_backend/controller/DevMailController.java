package org.sujan.stockflow_backend.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.sujan.stockflow_backend.mail.EmailMessage;
import org.sujan.stockflow_backend.mail.EmailService;
import org.sujan.stockflow_backend.mail.EmailTemplates;

/**
 * DEVELOPMENT ONLY. It does not exist unless app.mail.test-endpoint=true, so it is
 * absent in production. It lets an Admin send a sample of each email to check the look.
 */
@ConditionalOnProperty(name = "app.mail.test-endpoint", havingValue = "true")
@PreAuthorize("hasRole('ADMIN')")
@RestController
@RequestMapping("api/dev")
public class DevMailController {

    public record TestMailRequest(
            @NotBlank @Email String to,
            String type          // test (default), invite, reset, notsetup
    ) {
    }

    private final EmailService emailService;

    public DevMailController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping("/test-email")
    public ResponseEntity<Void> sendTestEmail(@Valid @RequestBody TestMailRequest request) {
        String to = request.to().trim();
        String type = request.type() == null ? "test" : request.type().toLowerCase();

        EmailMessage message = switch (type) {
            case "invite" -> EmailTemplates.invite(to, "Priya", "Samir", "Samir Enterprise",
                    "Staff", "K7QM2XTA", 72);
            case "reset" -> EmailTemplates.resetCode(to, "Priya", "483920", 15);
            case "notsetup" -> EmailTemplates.accountNotSetUp(to, "Priya");
            default -> EmailTemplates.test(to);
        };

        emailService.send(message);
        return ResponseEntity.accepted().build();   // 202: queued, not necessarily delivered yet
    }
}