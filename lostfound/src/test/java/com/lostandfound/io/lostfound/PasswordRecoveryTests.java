package com.lostandfound.io.lostfound;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lostandfound.io.lostfound.controller.lostFoundController;
import com.lostandfound.io.lostfound.entity.user;
import com.lostandfound.io.lostfound.repository.foundRepo;
import com.lostandfound.io.lostfound.repository.lostFoundRepo;
import com.lostandfound.io.lostfound.repository.lostRepo;
import com.lostandfound.io.lostfound.service.RedisService;
import com.lostandfound.io.lostfound.service.ReportNotification;
import com.lostandfound.io.lostfound.service.lostFoundService;
import com.lostandfound.io.lostfound.util.AES;
import com.lostandfound.io.lostfound.util.EmailHelper;

class PasswordRecoveryTests {
    private static final String EMAIL = "user@example.test";
    private static final String NEW_PASSWORD = "New-test-password";
    private static final int CODE = 123456;
    private final lostFoundRepo users = mock(lostFoundRepo.class);
    private final RedisService redis = mock(RedisService.class);
    private final EmailHelper mail = mock(EmailHelper.class);
    private final user account = new user();
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        account.setId(7);
        account.setEmail(EMAIL);
        account.setPassword(AES.encrypt("Old-test-password"));
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(account));
        var service = new lostFoundService(mock(lostRepo.class), mock(foundRepo.class), users, mail, redis, new java.security.SecureRandom(), mock(ReportNotification.class), mock(com.lostandfound.io.lostfound.util.ReportPhotoStorage.class));
        mvc = MockMvcBuilders.standaloneSetup(new lostFoundController(service)).build();
    }

    @Test
    void loginRefreshAndLogoutUseTheSameUncacheableServerSession() throws Exception {
        var anonymous = mvc.perform(get("/session"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getRequest();
        assertNull(anonymous.getSession(false));

        var session = new MockHttpSession();
        String anonymousId = session.getId();
        mvc.perform(post("/login").session(session).contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"user@example.test","password":"Old-test-password"}
                """))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.id").value(7));
        assertNotEquals(anonymousId, session.getId());

        mvc.perform(get("/session").session(session))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.email").value(EMAIL));

        mvc.perform(post("/logout").session(session)).andExpect(status().isOk());
        assertTrue(session.isInvalid());
        mvc.perform(post("/logout")).andExpect(status().isOk());
        mvc.perform(get("/session")).andExpect(status().isUnauthorized());
    }

    @Test
    void registrationRequiresAValidCodeAndUsesItOnce() throws Exception {
        String registration = """
                {"name":"Test User","email":"user@example.test","mobile":1234567890,
                 "password":"Test-password","confirmpassword":"Test-password"}
                """;
        when(redis.issueRegistrationCode(eq(EMAIL), anyInt())).thenReturn(true, false);
        mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON).content(registration))
                .andExpect(status().isOk());
        var pending = org.mockito.ArgumentCaptor.forClass(user.class);
        verify(redis).saveUserDto(eq(EMAIL), pending.capture());
        assertEquals("Test-password", AES.decrypt(pending.getValue().getPassword()));
        assertNotEquals("Test-password", pending.getValue().getPassword());
        verify(mail).sendOtp(anyInt(), eq("Test User"), eq(EMAIL));
        when(redis.getUserDto(EMAIL)).thenReturn(pending.getValue());
        mvc.perform(get("/resend-otp/" + EMAIL)).andExpect(status().isTooManyRequests());

        when(redis.consumeRegistrationCode(EMAIL, CODE)).thenReturn(-2L, 1L, 0L);
        mvc.perform(post("/otp").param("email", EMAIL).param("otp", "" + CODE))
                .andExpect(status().isBadRequest());
        verify(users, never()).saveAndFlush(any());
        mvc.perform(post("/otp").param("email", EMAIL).param("otp", "" + CODE))
                .andExpect(status().isOk());
        mvc.perform(post("/otp").param("email", EMAIL).param("otp", "" + CODE))
                .andExpect(status().isBadRequest());
        verify(users).saveAndFlush(pending.getValue());
        verify(redis).clearRegistration(EMAIL);
    }

    @Test
    void sendsRecoveryCodeForKnownAccountAndLimitsRepeatedRequests() throws Exception {
        when(redis.issueResetCode(eq(7), anyInt())).thenReturn(true, false);
        mvc.perform(post("/forgot-password").param("email", EMAIL)).andExpect(status().isOk());
        mvc.perform(post("/forgot-password").param("email", EMAIL)).andExpect(status().isTooManyRequests());
        verify(mail).sendPasswordResetOtp(intThat(code -> code >= 100000 && code <= 999999), eq(EMAIL));
        verify(redis, never()).saveOtp(anyString(), anyInt());
    }

    @Test
    void acceptsUnknownEmailWithoutSendingMail() throws Exception {
        mvc.perform(post("/forgot-password").param("email", "unknown@example.test"))
                .andExpect(status().isOk());
        verifyNoInteractions(mail, redis);
    }

    @Test
    void rejectsMissingCodeShortPasswordOrMismatchBeforeVerifying() throws Exception {
        mvc.perform(post("/reset-password").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("email", EMAIL).param("password", NEW_PASSWORD).param("confirmPassword", NEW_PASSWORD))
                .andExpect(status().isBadRequest());
        reset("short", "short", 400);
        reset(NEW_PASSWORD, "Different-password", 400);
        verifyNoInteractions(redis);
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void rejectsWrongExpiredAndRateLimitedCodes() throws Exception {
        when(redis.verifyAndConsumeResetCode(7, CODE)).thenReturn(-2L, 0L, -1L);
        reset(NEW_PASSWORD, NEW_PASSWORD, 400);
        reset(NEW_PASSWORD, NEW_PASSWORD, 400);
        reset(NEW_PASSWORD, NEW_PASSWORD, 429);
        assertEquals("Old-test-password", AES.decrypt(account.getPassword()));
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void validCodeUpdatesPasswordAndConsumedCodeCannotResetAgain() throws Exception {
        when(redis.verifyAndConsumeResetCode(7, CODE)).thenReturn(1L, 0L);
        reset(NEW_PASSWORD, NEW_PASSWORD, 200);
        reset("Another-password", "Another-password", 400);
        verify(users).saveAndFlush(account);
        login(NEW_PASSWORD, 200);
        login("Old-test-password", 401);
        assertEquals(NEW_PASSWORD, AES.decrypt(account.getPassword()));
    }

    @Test
    void adminEndpointsRequireAdminSessionAndOnlyReturnDirectoryFields() throws Exception {
        var path = "/admin/users";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        var session = new MockHttpSession();
        session.setAttribute("user", account);
        account.setRole("USER");
        mvc.perform(get(path).session(session)).andExpect(status().isForbidden());
        account.setRole("ADMIN");
        when(users.findAll()).thenReturn(List.of(account));
        when(users.count()).thenReturn(1L);
        mvc.perform(get(path).session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value(EMAIL))
                .andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[0].confirmpassword").doesNotExist());
        mvc.perform(get("/admin/dashboard/stats").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(1));
    }

    @Test
    void signedInPasswordChangeRejectsWeakPasswords() throws Exception {
        var request = "{\"currentPassword\":\"Old-test-password\",\"newPassword\":\"short\",\"confirmPassword\":\"short\"}";
        mvc.perform(put("/change-password").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isUnauthorized());
        var session = new MockHttpSession();
        session.setAttribute("user", account);
        when(users.findById(7)).thenReturn(Optional.of(account));
        mvc.perform(put("/change-password").session(session).contentType(MediaType.APPLICATION_JSON)
                .content(request)).andExpect(status().isBadRequest());
        verify(users, never()).save(any());
    }

    private void login(String password, int expectedStatus) throws Exception {
        String request = "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(EMAIL, password);
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().is(expectedStatus));
    }

    private void reset(String password, String confirmation, int expectedStatus) throws Exception {
        mvc.perform(post("/reset-password").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("email", EMAIL).param("otp", Integer.toString(CODE))
                .param("password", password).param("confirmPassword", confirmation))
                .andExpect(status().is(expectedStatus));
    }
}
