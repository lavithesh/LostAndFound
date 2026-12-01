package com.lostandfound.io.lostfound;

import static org.hamcrest.Matchers.containsString;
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
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import com.lostandfound.io.lostfound.util.EmailHelper;

class EmailHelperTests {
    @Test
    void sendsThroughBrevoAndPropagatesProviderRejections() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var mail = new EmailHelper(mock(JavaMailSender.class), emailTemplates());
        ReflectionTestUtils.setField(mail, "http", builder.build());
        ReflectionTestUtils.setField(mail, "brevoKey", "test-key");
        ReflectionTestUtils.setField(mail, "resetSender", "otp@example.test");
        ReflectionTestUtils.setField(mail, "fromName", "Lost & Found");

        String endpoint = "https://api.brevo.com/v3/smtp/email";
        server.expect(requestTo(endpoint)).andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "test-key"))
                .andExpect(jsonPath("$.sender.email").value("otp@example.test"))
                .andExpect(jsonPath("$.to[0].email").value("user@example.test"))
                .andExpect(jsonPath("$.subject").value("Reset your Lost & Found password"))
                .andExpect(jsonPath("$.textContent").value(containsString("123456")))
                .andExpect(jsonPath("$.htmlContent").value(containsString("123456")))
                .andExpect(jsonPath("$.htmlContent").value(containsString("This code expires in 2 minutes.")))
                .andRespond(withStatus(HttpStatus.CREATED));
        server.expect(requestTo(endpoint))
                .andExpect(jsonPath("$.subject").value("Verify your Lost & Found email"))
                .andExpect(jsonPath("$.textContent").value(containsString("654321")))
                .andExpect(jsonPath("$.htmlContent").value(containsString("654321")))
                .andExpect(jsonPath("$.htmlContent").value(containsString("Hello &lt;Test&gt;,")))
                .andRespond(withStatus(HttpStatus.CREATED));
        server.expect(requestTo(endpoint))
                .andExpect(jsonPath("$.subject").value("New found item report"))
                .andExpect(jsonPath("$.htmlContent").value("<p>Keys</p>"))
                .andRespond(withStatus(HttpStatus.CREATED));
        server.expect(requestTo(endpoint)).andRespond(withStatus(HttpStatus.FORBIDDEN));

        mail.sendPasswordResetOtp(123456, "user@example.test");
        mail.sendOtp(654321, "<Test>", "user@example.test");
        mail.sendMessage("user@example.test", "New found item report", "Keys", "<p>Keys</p>");
        assertThrows(MailSendException.class, () -> mail.sendPasswordResetOtp(123456, "user@example.test"));
        server.verify();
    }

    static TemplateEngine emailTemplates() {
        var resolver = new ClassLoaderTemplateResolver();
        resolver.setTemplateMode("HTML");
        resolver.setPrefix("templates/");
        resolver.setCharacterEncoding("UTF-8");
        var engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }
}
