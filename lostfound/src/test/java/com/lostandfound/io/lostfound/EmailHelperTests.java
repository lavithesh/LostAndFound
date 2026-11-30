package com.lostandfound.io.lostfound;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.thymeleaf.TemplateEngine;

import com.lostandfound.io.lostfound.util.EmailHelper;

class EmailHelperTests {
    @Test
    void sendsThroughBrevoAndPropagatesProviderRejections() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var mail = new EmailHelper(mock(JavaMailSender.class), mock(TemplateEngine.class));
        ReflectionTestUtils.setField(mail, "http", builder.build());
        ReflectionTestUtils.setField(mail, "brevoKey", "test-key");
        ReflectionTestUtils.setField(mail, "resetSender", "otp@example.test");
        ReflectionTestUtils.setField(mail, "fromName", "Lost & Found");

        String endpoint = "https://api.brevo.com/v3/smtp/email";
        server.expect(requestTo(endpoint)).andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "test-key"))
                .andExpect(jsonPath("$.sender.email").value("otp@example.test"))
                .andExpect(jsonPath("$.to[0].email").value("user@example.test"))
                .andExpect(jsonPath("$.textContent").exists())
                .andRespond(withStatus(HttpStatus.CREATED));
        server.expect(requestTo(endpoint)).andRespond(withStatus(HttpStatus.FORBIDDEN));

        mail.sendPasswordResetOtp(123456, "user@example.test");
        assertThrows(MailSendException.class, () -> mail.sendPasswordResetOtp(123456, "user@example.test"));
        server.verify();
    }
}
