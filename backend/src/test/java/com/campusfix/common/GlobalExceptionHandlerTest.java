package com.campusfix.common;

import com.campusfix.common.exception.BadRequestException;
import com.campusfix.common.exception.GlobalExceptionHandler;
import com.campusfix.common.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks that every kind of error comes back in the same JSON format,
 * using a tiny fake controller (no database needed).
 */
class GlobalExceptionHandlerTest {

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new FakeController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void notFound() throws Exception {
        mockMvc.perform(get("/fake/7"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Thing not found with id 7"))
                .andExpect(jsonPath("$.path").value("/fake/7"));
    }

    @Test
    void validationErrorsListEachField() throws Exception {
        mockMvc.perform(post("/fake").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Name is required"));
    }

    @Test
    void malformedJson() throws Exception {
        mockMvc.perform(post("/fake").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void wrongPathVariableType() throws Exception {
        mockMvc.perform(get("/fake/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void businessRuleError() throws Exception {
        mockMvc.perform(get("/fake/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void unexpectedErrorHidesDetails() throws Exception {
        mockMvc.perform(get("/fake/-1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("Something went wrong. Please try again later."));
    }

    record FakeRequest(@NotBlank(message = "Name is required") String name) {}

    @RestController
    static class FakeController {
        @GetMapping("/fake/{id}")
        String get(@PathVariable Long id) {
            if (id == 0) throw new BadRequestException("Id must not be zero");
            if (id < 0) throw new IllegalStateException("secret internal detail");
            throw new ResourceNotFoundException("Thing", id);
        }

        @PostMapping("/fake")
        String create(@Valid @RequestBody FakeRequest request) {
            return "ok";
        }
    }
}
