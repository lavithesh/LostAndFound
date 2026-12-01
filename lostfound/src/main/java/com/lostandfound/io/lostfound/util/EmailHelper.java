package com.lostandfound.io.lostfound.util;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmailHelper {
    private static final String EXPIRY = "This code expires in 2 minutes.";
    private static final String SAFETY_NOTE = "Keep this code private. If you didn't request it, you can ignore this email.";

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${app.mail.from:${spring.mail.username:no-reply@lostandfound.com}}")
    private String resetSender;

    @Value("${app.mail.brevo.api.key:}")
    private String brevoKey;

    @Value("${app.mail.from.name:Lost & Found}")
    private String fromName;

    private final RestClient http = buildClient();

    private static RestClient buildClient() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder().requestFactory(factory).build();
    }

    private void sendViaHttps(String email, String subject, String plainText, String html) {
        try {
            http.post().uri("https://api.brevo.com/v3/smtp/email")
                    .header("api-key", brevoKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("sender", Map.of("name", fromName, "email", resetSender),
                            "to", List.of(Map.of("email", email)), "subject", subject,
                            "textContent", plainText, "htmlContent", html))
                    .retrieve().toBodilessEntity();
        } catch (RestClientResponseException failure) {
            log.warn("Brevo rejected email with HTTP {}", failure.getStatusCode().value());
            throw new MailSendException("Brevo did not accept the email.");
        } catch (RestClientException failure) {
            log.warn("Brevo email request failed: {}", failure.getClass().getSimpleName());
            throw new MailSendException("The email provider could not accept the email.");
        }
    }

    public void sendPasswordResetOtp(int otp, String email) {
        sendCode(email, otp, "Reset your Lost & Found password", "Reset your password", "",
                "Enter the code below in Lost & Found to reset your password.");
    }

    public void sendOtp(int otp, String name, String email) {
        String greeting = name == null || name.isBlank() ? "Hello," : "Hello " + name + ",";
        sendCode(email, otp, "Verify your Lost & Found email", "Verify your email address", greeting,
                "Enter the code below in Lost & Found to finish creating your account.");
    }

    private void sendCode(String email, int otp, String subject, String heading, String greeting, String instructions) {
        String plainText = (greeting.isEmpty() ? "" : greeting + "\n\n") + instructions + "\n\n"
                + "One-time code: " + otp + "\n\n" + EXPIRY + " " + SAFETY_NOTE;
        var context = new Context();
        context.setVariables(Map.of("heading", heading, "greeting", greeting, "instructions", instructions,
                "otp", otp, "expiry", EXPIRY, "note", SAFETY_NOTE));

        String html;
        try {
            html = templateEngine.process("email-template.html", context);
        } catch (RuntimeException failure) {
            log.warn("Could not render OTP email: {}", failure.getClass().getSimpleName());
            throw new MailSendException("The verification email could not be prepared.");
        }

        sendMessage(email, subject, plainText, html);
    }

    public void sendMessage(String email, String subject, String plainText, String html) {
        if (!brevoKey.isBlank()) {
            sendViaHttps(email, subject, plainText, html);
            return;
        }

        try {
            var message = mailSender.createMimeMessage();
            var helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(resetSender, fromName);
            helper.setTo(email);
            helper.setSubject(subject);
            helper.setText(plainText, html);
            mailSender.send(message);
        } catch (MessagingException | UnsupportedEncodingException failure) {
            throw new MailSendException("The email could not be prepared.");
        }
    }
}
