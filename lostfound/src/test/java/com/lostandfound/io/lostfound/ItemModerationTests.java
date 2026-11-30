package com.lostandfound.io.lostfound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import java.security.SecureRandom;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;

import com.lostandfound.io.lostfound.entity.ItemClaim.ItemType;
import com.lostandfound.io.lostfound.entity.foundItem;
import com.lostandfound.io.lostfound.entity.lostItem;
import com.lostandfound.io.lostfound.entity.user;
import com.lostandfound.io.lostfound.repository.foundRepo;
import com.lostandfound.io.lostfound.repository.lostFoundRepo;
import com.lostandfound.io.lostfound.repository.lostRepo;
import com.lostandfound.io.lostfound.service.ReportNotification;
import com.lostandfound.io.lostfound.service.RedisService;
import com.lostandfound.io.lostfound.service.lostFoundService;
import com.lostandfound.io.lostfound.util.EmailHelper;

class ItemModerationTests {
    @Test
    void adminsCanModifyBothReportTypesAndRegularUsersStillNeedOwnership() {
        var lost = mock(lostRepo.class);
        var found = mock(foundRepo.class);
        var service = new lostFoundService(lost, found, mock(lostFoundRepo.class),
                mock(EmailHelper.class), mock(RedisService.class), new SecureRandom(),
                mock(ReportNotification.class), mock(com.lostandfound.io.lostfound.util.ReportPhotoStorage.class));

        var lostReport = new lostItem();
        lostReport.setUserId(25);
        var foundReport = foundReport(25);
        when(lost.findById(1)).thenReturn(Optional.of(lostReport));
        when(found.findById(1)).thenReturn(Optional.of(foundReport));

        var regular = session(5, "USER");
        assertEquals("You are not authorized to update this item", service.upLostItem(new lostItem(), 1, regular));
        assertEquals("You are not authorized to update this item", service.upFoundItem(new foundItem(), 1, regular));
        assertEquals("You are not authorized to delete this item", service.delLostItem(1, regular));
        assertEquals("You are not authorized to delete this item", service.delFoundItem(1, regular));

        var admin = session(5, "ADMIN");
        service.upLostItem(new lostItem(), 1, admin);
        service.upFoundItem(new foundItem(), 1, admin);
        service.delLostItem(1, admin);
        service.delFoundItem(1, admin);
        verify(lost).save(lostReport);
        verify(found).save(foundReport);
        verify(lost).deleteById(1);
        verify(found).deleteById(1);
        assertEquals(25, lostReport.getUserId());
        assertEquals(25, foundReport.getUserId());
    }

    @Test
    void emailsEveryRegisteredAddressOnceForBothReportTypes() {
        var users = mock(lostFoundRepo.class);
        var mail = mock(JavaMailSender.class);
        var notification = new ReportNotification(users, mail);
        ReflectionTestUtils.setField(notification, "sender", "notifications@example.test");
        ReflectionTestUtils.setField(notification, "publicUrl", "http://localhost:5173/");
        when(users.findAllProjectedBy()).thenReturn(List.of(
                () -> "owner@example.test", () -> "finder@example.test",
                () -> " FINDER@example.test ", () -> "", () -> null));

        notification.announce(ItemType.LOST, 21, "Backpack");
        notification.announce(ItemType.FOUND, 22, "Keys");

        var messages = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, times(4)).send(messages.capture());
        assertEquals(List.of("owner@example.test", "finder@example.test",
                "owner@example.test", "finder@example.test"),
                messages.getAllValues().stream().map(message -> message.getTo()[0]).toList());
        assertEquals(true, messages.getAllValues().stream().limit(2)
                .allMatch(message -> message.getText().endsWith("/item/lost/21")));
        assertEquals(true, messages.getAllValues().stream().skip(2)
                .allMatch(message -> message.getText().endsWith("/item/found/22")));
    }

    private foundItem foundReport(int owner) {
        var report = new foundItem();
        report.setUserId(owner);
        return report;
    }

    private MockHttpSession session(int id, String role) {
        var account = new user();
        account.setId(id);
        account.setRole(role);
        var session = new MockHttpSession();
        session.setAttribute("user", account);
        return session;
    }
}
