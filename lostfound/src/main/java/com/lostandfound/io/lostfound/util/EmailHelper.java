package com.lostandfound.io.lostfound.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class EmailHelper {

	private static final String FROM_EMAIL = "lostandfound.com";
	private static final String FROM_NAME = "Lost-And-Found";
	private static final String SUBJECT = "Otp for Creating Account with LostAndFound";
	private static final String TEMPLATE = "email-template.html";

	private final JavaMailSender mailSender;
	private final TemplateEngine templateEngine;

    @Value("${app.mail.from:${spring.mail.username:no-reply@lostandfound.com}}")
    private String resetSender;

    public void sendPasswordResetOtp(int otp, String email) {
        var message = new org.springframework.mail.SimpleMailMessage();
        message.setFrom(resetSender);
        message.setTo(email);
        message.setSubject("Reset your Lost & Found password");
        message.setText("Your password reset code is " + otp
                + ". It expires in 2 minutes. If you did not request a reset, you can ignore this email.");
        mailSender.send(message);
    }

	@Async
	public void sendOtp(int otp, String name, String email) {

		try {
			MimeMessage message = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, true);

			helper.setFrom(FROM_EMAIL, FROM_NAME);
			helper.setTo(email);
			helper.setSubject(SUBJECT);

			Context context = new Context();
			context.setVariable("name", name);
			context.setVariable("otp", otp);

			String body = templateEngine.process(TEMPLATE, context);
			helper.setText(body, true);

			mailSender.send(message);

		} catch (Exception ex) {
			System.err.println("Failed to send OTP mail for email: " + email);
		}
	}
}

