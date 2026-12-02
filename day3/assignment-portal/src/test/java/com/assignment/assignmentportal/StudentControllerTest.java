package com.assignment.assignmentportal;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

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
class StudentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void studentCanBeCreatedReadUpdatedAndDeleted() throws Exception {
        String rollNumber = uniqueValue("ROLL");
        String email = uniqueValue("student") + "@example.com";

        String createdResponse = mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(studentJson("Asha Patel", rollNumber, email, 2)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.name").value("Asha Patel"))
                .andExpect(jsonPath("$.rollNumber").value(rollNumber))
                .andReturn()
                .getResponse()
                .getContentAsString();

        long id = objectMapper.readTree(createdResponse).get("id").asLong();

        mockMvc.perform(get("/api/students/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));

        mockMvc.perform(get("/api/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists());

        mockMvc.perform(put("/api/students/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(studentJson("Asha Patel Updated", rollNumber, email, 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Asha Patel Updated"))
                .andExpect(jsonPath("$.year").value(3));

        mockMvc.perform(delete("/api/students/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/students/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateRollNumberAndEmailReturnConflict() throws Exception {
        String rollNumber = uniqueValue("ROLL");
        String email = uniqueValue("student") + "@example.com";

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(studentJson("First Student", rollNumber, email, 1)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(studentJson("Second Student", rollNumber, uniqueValue("student") + "@example.com", 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Roll number is already in use"));

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(studentJson("Third Student", uniqueValue("ROLL"), email, 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Email is already in use"));
    }

    @Test
    void invalidStudentFieldsReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(studentJson(" ", uniqueValue("ROLL"), "not-an-email", 5)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Name is required")))
                .andExpect(jsonPath("$.error", containsString("Email must be a valid email address")))
                .andExpect(jsonPath("$.error", containsString("Year must be between 1 and 4")));
    }

    @Test
    void missingStudentReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/students/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Student with ID 999999 was not found"));
    }

    private String studentJson(String name, String rollNumber, String email, int year) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "name", name,
                "rollNumber", rollNumber,
                "email", email,
                "department", "Computer Science",
                "year", year));
    }

    private String uniqueValue(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }
}
