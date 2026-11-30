package com.lostandfound.io.lostfound.service;

import java.util.HashSet;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.lostandfound.io.lostfound.entity.ItemClaim.ItemType;
import com.lostandfound.io.lostfound.repository.lostFoundRepo;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReportNotification {
    private static final Logger log = LoggerFactory.getLogger(ReportNotification.class);
    private final lostFoundRepo users;
    private final JavaMailSender mail;

    @Value("${app.mail.from:${spring.mail.username:no-reply@lostandfound.com}}")
    private String sender;

    @Value("${app.public-url:${app.cors.allowed-origin:http://localhost:5173}}")
    private String publicUrl;

    @Async
    public void announce(ItemType type, int itemId, String itemName) {
        String kind = type.name().toLowerCase(Locale.ROOT);
        String reportUrl = publicUrl.replaceFirst("/+$", "") + "/item/" + kind + "/" + itemId;
        String subject = type == ItemType.LOST ? "New lost item report" : "New found item report";
        String text = subject + ": " + itemName + "."
                + "\n\nOpen the report in Lost & Found to view the details and request contact if you recognize the item.\n\n"
                + reportUrl;

        var addressed = new HashSet<String>();
        int failures = 0;
        for (var recipient : users.findAllProjectedBy()) {
            String email = recipient.getEmail();
            if (email == null || email.isBlank() || !addressed.add(email.strip().toLowerCase(Locale.ROOT))) {
                continue;
            }
            var message = new SimpleMailMessage();
            message.setFrom(sender);
            message.setTo(email.strip());
            message.setSubject(subject);
            message.setText(text);
            try {
                mail.send(message);
            } catch (MailException failure) {
                failures++;
            }
        }
        if (failures > 0) {
            log.warn("Could not deliver {} notifications for {} report {}", failures, kind, itemId);
        }
    }
}
