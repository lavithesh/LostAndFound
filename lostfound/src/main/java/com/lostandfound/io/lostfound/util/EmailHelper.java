package com.lostandfound.io.lostfound.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.mail.MailSendException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class EmailHelper {

	private static final String FROM_NAME = "Lost-And-Found";
	private static final String SUBJECT = "Otp for Creating Account with LostAndFound";
	private static final String TEMPLATE = "email-template.html";

	private final JavaMailSender mailSender;
	private final TemplateEngine templateEngine;

    @Value("${app.mail.from:${spring.mail.username:no-reply@lostandfound.com}}")
    private String resetSender;

    @Value("${app.mail.resend-api-key:}")
    private String resendKey;

    private final RestClient http = buildClient();

    private static RestClient buildClient() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder().requestFactory(factory).build();
    }

    private void sendViaHttps(String email, String subject, String body, boolean html) {
        try {
            http.post().uri("https://api.resend.com/emails")
                    .headers(headers -> headers.setBearerAuth(resendKey))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("from", resetSender, "to", List.of(email), "subject", subject,
                            html ? "html" : "text", body))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException failure) {
            throw new MailSendException("The email provider could not accept the OTP email.");
        }
    }

    public void sendPasswordResetOtp(int otp, String email) {
        var message = new org.springframework.mail.SimpleMailMessage();
        message.setFrom(resetSender);
        message.setTo(email);
        message.setSubject("Reset your Lost & Found password");
        message.setText("Your password reset code is " + otp
                + ". It expires in 2 minutes. If you did not request a reset, you can ignore this email.");
        if (!resendKey.isBlank()) {
            sendViaHttps(email, message.getSubject(), message.getText(), false);
        } else {
            mailSender.send(message);
        }
    }

	public void sendOtp(int otp, String name, String email) {

		try {
			if (!resendKey.isBlank()) {
                var context = new Context();
                context.setVariable("name", name);
                context.setVariable("otp", otp);
                sendViaHttps(email, SUBJECT, templateEngine.process(TEMPLATE, context), true);
                return;
            }
			MimeMessage message = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, true);

			helper.setFrom(resetSender, FROM_NAME);
			helper.setTo(email);
			helper.setSubject(SUBJECT);

			Context context = new Context();
			context.setVariable("name", name);
			context.setVariable("otp", otp);

			String body = templateEngine.process(TEMPLATE, context);
			helper.setText(body, true);

			mailSender.send(message);

		} catch (Exception ex) {
			throw new MailSendException("The verification email could not be sent.");
		}
	}
}

