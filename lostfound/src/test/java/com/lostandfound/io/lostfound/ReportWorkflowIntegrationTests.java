package com.lostandfound.io.lostfound;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.UUID;
import javax.imageio.ImageIO;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lostandfound.io.lostfound.entity.user;
import com.lostandfound.io.lostfound.repository.lostFoundRepo;
import com.lostandfound.io.lostfound.service.ReportNotification;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReportWorkflowIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired lostFoundRepo users;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @MockitoBean ReportNotification mailNotification;

    @Test
    void uploadedPhotoIsServedAndCanBeKeptReplacedOrRemoved() throws Exception {
        var owner = session("USER");
        var other = session("USER");
        var files = new ArrayList<Path>();
        try {
            for (String type : new String[] {"lost", "found"}) {
                String endpoint = "/" + type + "Item";
                byte[] first = png(0x226644);
                var saved = json.readTree(mvc.perform(multipart(endpoint).file(photo(first)).session(owner)
                        .param("itemName", "Test backpack").param("dateLost", "2026-11-30")
                        .param("status", type.toUpperCase()))
                        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
                String initial = savePath(saved.get("image").asText(), files);
                String report = endpoint + "/" + saved.get("id").asInt();
                verify(mailNotification).announce(com.lostandfound.io.lostfound.entity.ItemClaim.ItemType.valueOf(type.toUpperCase()),
                        saved.get("id").asInt(), "Test backpack");
                mvc.perform(get(initial)).andExpect(status().isOk()).andExpect(content().bytes(first));

                mvc.perform(multipart(HttpMethod.PUT, report).file(photo(first)).session(other))
                        .andExpect(status().isForbidden());
                mvc.perform(multipart(HttpMethod.PUT, report).session(owner).param("itemName", "Same photo"))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.image").value(initial));
                mvc.perform(multipart(HttpMethod.PUT, report).file(photo("not an image".getBytes())).session(owner))
                        .andExpect(status().isBadRequest());
                mvc.perform(get(report)).andExpect(jsonPath("$.image").value(initial));

                byte[] second = png(0x775544);
                var updated = json.readTree(mvc.perform(multipart(HttpMethod.PUT, report).file(photo(second))
                        .session(owner).param("itemName", "Updated photo"))
                        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
                String replacement = savePath(updated.get("image").asText(), files);
                assertNotEquals(initial, replacement);
                mvc.perform(get(replacement)).andExpect(status().isOk()).andExpect(content().bytes(second));

                mvc.perform(multipart(HttpMethod.PUT, report).session(owner).param("removeImage", "true"))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.image").doesNotExist());
                mvc.perform(get(endpoint + "/2147483647")).andExpect(status().isNotFound());
            }
        } finally {
            for (Path file : files) Files.deleteIfExists(file);
        }
    }

    @Test
    void requestPersistsAndOnlyApprovedRequesterSeesContact() throws Exception {
        var owner = session("USER");
        var requester = session("USER");
        var admin = session("ADMIN");
        var saved = json.readTree(mvc.perform(post("/foundItem").session(owner).param("itemName", "Test return"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        int itemId = saved.get("id").asInt();
        String claim = """
                {"itemType":"FOUND","itemId":%d,"message":"Recognized by its stitched label."}
                """.formatted(itemId);
        var requested = json.readTree(mvc.perform(post("/claims").session(requester)
                .contentType(MediaType.APPLICATION_JSON).content(claim))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.contact").doesNotExist())
                .andReturn().getResponse().getContentAsString());
        long id = requested.get("id").asLong();
        mvc.perform(get("/claims/received").session(owner).param("itemType", "FOUND").param("itemId", "" + itemId))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].contact").doesNotExist());
        mvc.perform(get("/claims/received").session(requester).param("itemType", "FOUND").param("itemId", "" + itemId))
                .andExpect(status().isForbidden());
        mvc.perform(get("/claims/mine").session(requester)).andExpect(jsonPath("$[0].contact").doesNotExist());
        mvc.perform(put("/admin/claims/" + id).session(admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\":\"APPROVED\"}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.contact.email").value(((user) owner.getAttribute("user")).getEmail()));
        mvc.perform(get("/claims/mine").session(requester)).andExpect(jsonPath("$[0].status").value("APPROVED"))
                .andExpect(jsonPath("$[0].contact.email").value(((user) owner.getAttribute("user")).getEmail()));
    }

    @Test
    void databasePhotoSurvivesANewStorageInstance() throws Exception {
        var storage = new com.lostandfound.io.lostfound.util.ReportPhotoStorage(jdbc, true);
        byte[] image = png(0x123456);
        String url = storage.store(photo(image), Path.of("unused-for-database"));
        assertTrue(url.startsWith("/uploads/stored/"));
        var restarted = new com.lostandfound.io.lostfound.util.ReportPhotoStorage(jdbc, true);
        var controller = new com.lostandfound.io.lostfound.controller.StoredPhotoController(restarted);
        org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(controller).build()
                .perform(get(url)).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(image));
        mvc.perform(get("/lostItem")).andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    private MockHttpSession session(String role) {
        var account = new user();
        account.setName("Temporary workflow test");
        account.setEmail(UUID.randomUUID() + "@example.test");
        account.setRole(role);
        var session = new MockHttpSession();
        session.setAttribute("user", users.saveAndFlush(account));
        return session;
    }

    private byte[] png(int color) throws Exception {
        var image = new BufferedImage(24, 36, BufferedImage.TYPE_INT_RGB);
        image.setRGB(5, 5, color);
        var output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private MockMultipartFile photo(byte[] bytes) {
        return new MockMultipartFile("imageFile", "test.png", "image/png", bytes);
    }

    private String savePath(String url, ArrayList<Path> files) {
        assertTrue(url.matches("/uploads/items/[a-f0-9-]+[.]png"));
        files.add(Path.of(url.substring(1)));
        return url;
    }
}
