package com.campusfix.category;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import com.campusfix.support.TestUsers;
import com.campusfix.user.Role;
import com.campusfix.user.UserRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CategoryControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CategoryRepository repository;

    @Autowired
    UserRepository userRepository;

    String adminId;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
        repository.deleteAll();
        adminId = TestUsers.save(userRepository, "Test Admin", Role.ADMIN);
    }

    private String create(String json) throws Exception {
        return mockMvc.perform(post("/api/v1/categories").header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
    }

    @Test
    void createReturnsActiveCategory() throws Exception {
        mockMvc.perform(post("/api/v1/categories").header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Air Conditioning\",\"description\":\"AC units\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Air Conditioning"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void invalidBodyReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/categories").header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
    }

    @Test
    void duplicateNameReturns409() throws Exception {
        create("{\"name\":\"Electrical\"}");

        mockMvc.perform(post("/api/v1/categories").header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"electrical\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_RESOURCE"));
    }

    @Test
    void softDeleteHidesFromActiveListButKeepsRow() throws Exception {
        String location = create("{\"name\":\"Plumbing\"}");
        create("{\"name\":\"Furniture\"}");

        mockMvc.perform(delete(location).header("X-User-Id", adminId)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/categories").param("active", "true"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Furniture"));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void updateCanReactivate() throws Exception {
        String location = create("{\"name\":\"Cleaning\"}");
        mockMvc.perform(delete(location).header("X-User-Id", adminId));

        mockMvc.perform(put(location).header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cleaning & Hygiene\",\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cleaning & Hygiene"))
                .andExpect(jsonPath("$.active").value(true));
    }
}
