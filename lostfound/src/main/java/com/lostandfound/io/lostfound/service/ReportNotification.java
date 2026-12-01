package com.lostandfound.io.lostfound.service;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.lostandfound.io.lostfound.entity.ItemClaim.ItemType;
import com.lostandfound.io.lostfound.repository.lostFoundRepo;
import com.lostandfound.io.lostfound.util.EmailHelper;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReportNotification {
    private static final Logger log = LoggerFactory.getLogger(ReportNotification.class);
    private final lostFoundRepo users;
    private final EmailHelper mail;
    private final TemplateEngine templateEngine;

    @Value("${app.public-url:${app.cors.allowed-origin:http://localhost:5173}}")
    private String publicUrl;

    @Async
    public void announce(ItemType type, int itemId, String itemName) {
        String kind = type.name().toLowerCase(Locale.ROOT);
        String reportUrl = publicUrl.replaceFirst("/+$", "") + "/item/" + kind + "/" + itemId;
        String subject = type == ItemType.LOST ? "New lost item report" : "New found item report";
        String name = itemName == null || itemName.isBlank() ? "Reported item" : itemName;
        String instructions = type == ItemType.LOST
                ? "Recognize this item? Open the report to see the details and request contact if you can help."
                : "Think this might be yours? Open the report to see the details and request contact.";
        String actionLabel = "View " + kind + " item report";
        String text = subject + "\n\n" + name + "\n\n" + instructions + "\n\n" + actionLabel + ": " + reportUrl;
        var context = new Context();
        context.setVariables(Map.of("heading", subject, "itemName", name, "instructions", instructions,
                "actionLabel", actionLabel, "reportUrl", reportUrl));
        String html = templateEngine.process("email-template.html", context);

        var addressed = new HashSet<String>();
        int failures = 0;
        for (var recipient : users.findAllProjectedBy()) {
            String email = recipient.getEmail();
            if (email == null || email.isBlank() || !addressed.add(email.strip().toLowerCase(Locale.ROOT))) {
                continue;
            }
            try {
                mail.sendMessage(email.strip(), subject, text, html);
            } catch (MailException failure) {
                failures++;
            }
        }
        if (failures > 0) {
            log.warn("Could not deliver {} notifications for {} report {}", failures, kind, itemId);
        }
    }
}
