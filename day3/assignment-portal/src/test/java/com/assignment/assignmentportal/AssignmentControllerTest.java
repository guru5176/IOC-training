package com.assignment.assignmentportal;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AssignmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void assignmentCanBeCreatedReadUpdatedAndDeleted() throws Exception {
        String assignmentJson = assignmentJson("Algebra homework");

        String createdResponse = mockMvc.perform(post("/api/assignments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentJson))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.title").value("Algebra homework"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        long id = objectMapper.readTree(createdResponse).get("id").asLong();
        String createdAt = objectMapper.readTree(createdResponse).get("createdAt").asText();

        mockMvc.perform(get("/api/assignments/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject").value("Mathematics"))
                .andExpect(jsonPath("$.deadline").value("2026-03-15"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        mockMvc.perform(get("/api/assignments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));

        mockMvc.perform(put("/api/assignments/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentJson("Updated algebra homework")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated algebra homework"))
                .andExpect(jsonPath("$.createdAt").value(createdAt));

        mockMvc.perform(delete("/api/assignments/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/assignments/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidAssignmentAndInvalidDeadlineAreRejected() throws Exception {
        mockMvc.perform(post("/api/assignments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentJson(" ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Title is required")));

        mockMvc.perform(post("/api/assignments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"
                                + "\"title\":\"Late assignment\","
                                + "\"description\":\"Dates are out of order\","
                                + "\"subject\":\"Mathematics\","
                                + "\"assignedDate\":\"2026-03-10\","
                                + "\"deadline\":\"2026-03-10\""
                                + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Deadline must be after the assigned date"));
    }

    @Test
    void missingAssignmentReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/assignments/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Assignment with ID 999999 was not found"));
    }

    private String assignmentJson(String title) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "title", title,
                "description", "Complete exercises 1 through 10",
                "subject", "Mathematics",
                "assignedDate", "2026-03-01",
                "deadline", "2026-03-15"));
    }
}
