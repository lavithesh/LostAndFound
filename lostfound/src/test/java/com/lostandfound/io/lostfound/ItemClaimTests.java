package com.lostandfound.io.lostfound;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lostandfound.io.lostfound.controller.ItemClaimController;
import com.lostandfound.io.lostfound.entity.ItemClaim;
import com.lostandfound.io.lostfound.entity.ItemClaim.ItemType;
import com.lostandfound.io.lostfound.entity.ItemClaim.Status;
import com.lostandfound.io.lostfound.entity.lostItem;
import com.lostandfound.io.lostfound.entity.user;
import com.lostandfound.io.lostfound.repository.ItemClaimRepository;
import com.lostandfound.io.lostfound.repository.foundRepo;
import com.lostandfound.io.lostfound.repository.lostFoundRepo;
import com.lostandfound.io.lostfound.repository.lostRepo;
import com.lostandfound.io.lostfound.service.ItemClaimService;

class ItemClaimTests {
    @Test
    void onlyRequesterGetsContactAfterAdminApproval() throws Exception {
        var claims = mock(ItemClaimRepository.class);
        var lost = mock(lostRepo.class);
        var users = mock(lostFoundRepo.class);
        var mvc = MockMvcBuilders.standaloneSetup(
                new ItemClaimController(new ItemClaimService(claims, lost, mock(foundRepo.class), users)))
                .build();
        var item = new lostItem();
        item.setId(10);
        item.setUserId(3);
        item.setItemName("Backpack");
        when(lost.findById(10)).thenReturn(Optional.of(item));

        var owner = account(3, "USER");
        owner.setEmail("owner@example.test");
        owner.setMobile(1234567890L);
        var requester = account(4, "USER");
        requester.setEmail("requester@example.test");
        when(users.findById(3)).thenReturn(Optional.of(owner));
        when(users.findById(4)).thenReturn(Optional.of(requester));

        var claim = new ItemClaim(ItemType.LOST, 10, 4, "I found a matching backpack.");
        ReflectionTestUtils.setField(claim, "id", 1L);
        when(claims.saveAndFlush(any(ItemClaim.class))).thenReturn(claim);
        when(claims.findForReview(1L)).thenReturn(Optional.of(claim));
        when(claims.findAllByOrderByIdDesc()).thenReturn(List.of(claim));
        when(claims.findByRequesterIdOrderByIdDesc(4)).thenReturn(List.of(claim));

        String request = """
                {"itemType":"LOST","itemId":10,"message":"I found a matching backpack."}
                """;
        mvc.perform(post("/claims").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/claims").session(session(owner)).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/claims").session(session(requester)).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.contact").doesNotExist());
        mvc.perform(get("/claims/mine").session(session(requester)))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].contact").doesNotExist());

        String approve = """
                {"decision":"APPROVED"}
                """;
        mvc.perform(put("/admin/claims/1").session(session(requester)).contentType(MediaType.APPLICATION_JSON).content(approve))
                .andExpect(status().isForbidden());
        var admin = session(account(5, "ADMIN"));
        mvc.perform(get("/admin/claims").session(admin))
                .andExpect(jsonPath("$[0].requester.email").value("requester@example.test"))
                .andExpect(jsonPath("$[0].message").value("I found a matching backpack."))
                .andExpect(jsonPath("$[0].contact").doesNotExist());
        mvc.perform(put("/admin/claims/1").session(admin).contentType(MediaType.APPLICATION_JSON).content(approve))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value(Status.APPROVED.name()))
                .andExpect(jsonPath("$.contact.email").value("owner@example.test"))
                .andExpect(jsonPath("$.contact.mobile").value(1234567890L));
        mvc.perform(put("/admin/claims/1").session(admin).contentType(MediaType.APPLICATION_JSON).content(approve))
                .andExpect(status().isConflict());
        mvc.perform(get("/claims/mine").session(session(requester)))
                .andExpect(jsonPath("$[0].contact.email").value("owner@example.test"));
        mvc.perform(get("/claims/mine").session(session(owner)))
                .andExpect(jsonPath("$.length()").value(0));
    }

    private user account(int id, String role) {
        var account = new user();
        account.setId(id);
        account.setRole(role);
        return account;
    }

    private MockHttpSession session(user account) {
        var session = new MockHttpSession();
        session.setAttribute("user", account);
        return session;
    }
}
