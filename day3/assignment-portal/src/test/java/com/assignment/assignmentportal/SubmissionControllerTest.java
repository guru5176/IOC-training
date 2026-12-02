package com.assignment.assignmentportal;

import com.assignment.assignmentportal.entity.Student;
import com.assignment.assignmentportal.entity.Submission;
import com.assignment.assignmentportal.model.Assignment;
import com.assignment.assignmentportal.repository.AssignmentRepository;
import com.assignment.assignmentportal.repository.StudentRepository;
import com.assignment.assignmentportal.repository.SubmissionRepository;
import com.assignment.assignmentportal.service.SubmissionFileStorageService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SubmissionControllerTest {

    private static final byte[] VALID_PDF = "%PDF-1.4\nExample document".getBytes();
    private static final byte[] VALID_DOC = {
            (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0,
            (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1
    };

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Autowired
    private SubmissionFileStorageService fileStorageService;

    @Value("${app.upload.dir}")
    private String uploadDirectory;

    private Student student;
    private Assignment assignment;

    @BeforeEach
    void setUp() {
        String unique = UUID.randomUUID().toString();
        student = new Student();
        student.setName("Test Student");
        student.setRollNumber("SUB-" + unique);
        student.setEmail("submission-" + unique + "@example.com");
        student.setDepartment("Computer Science");
        student.setYear(2);
        student = studentRepository.saveAndFlush(student);

        assignment = createAssignment(LocalDate.now().plusDays(7));
    }

    @AfterEach
    void cleanUp() throws Exception {
        for (Submission submission : submissionRepository.findAll()) {
            fileStorageService.delete(submission.getFilePath());
        }
        submissionRepository.deleteAll();
        if (student != null && studentRepository.existsById(student.getId())) {
            studentRepository.deleteById(student.getId());
        }
        if (assignment != null && assignmentRepository.existsById(assignment.getId())) {
            assignmentRepository.deleteById(assignment.getId());
        }

        Path uploadRoot = Path.of(uploadDirectory).toAbsolutePath().normalize();
        if (Files.exists(uploadRoot)) {
            try (var files = Files.list(uploadRoot)) {
                for (Path file : files.toList()) {
                    fileStorageService.delete(file.getFileName().toString());
                }
            }
        }
        assertTrue(Files.notExists(uploadRoot) || isDirectoryEmpty(uploadRoot),
                "Test uploads should be cleaned up");
        Files.deleteIfExists(uploadRoot);
    }

    @Test
    void createAndReadSubmissionThroughAllGetEndpoints() throws Exception {
        JsonNode created = createSubmission(student.getId(), assignment.getId(), pdfFile())
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.studentId").value(student.getId()))
                .andExpect(jsonPath("$.assignmentId").value(assignment.getId()))
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.filePath").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString()
                .transform(body -> readJson(body));

        long id = created.get("id").asLong();
        String storedFileName = created.get("fileName").asText();
        Path storedFile = Path.of(uploadDirectory).toAbsolutePath().normalize().resolve(storedFileName);
        assertTrue(Files.isRegularFile(storedFile));

        mockMvc.perform(get("/api/submissions/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        mockMvc.perform(get("/api/submissions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));

        mockMvc.perform(get("/api/submissions/student/{studentId}", student.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));

        mockMvc.perform(get("/api/submissions/assignment/{assignmentId}", assignment.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
    }

    @Test
    void unknownStudentAndAssignmentReturnNotFound() throws Exception {
        mockMvc.perform(multipart("/api/submissions")
                        .file(pdfFile())
                        .param("studentId", "999999999")
                        .param("assignmentId", assignment.getId().toString()))
                .andExpect(status().isNotFound());

        mockMvc.perform(multipart("/api/submissions")
                        .file(pdfFile())
                        .param("studentId", student.getId().toString())
                        .param("assignmentId", "999999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidFileTypeAndOversizedFileReturnBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/submissions")
                        .file(new MockMultipartFile("file", "notes.exe", "application/octet-stream", VALID_PDF))
                        .param("studentId", student.getId().toString())
                        .param("assignmentId", assignment.getId().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Only PDF, DOC, and DOCX")));

        byte[] tooLarge = new byte[10 * 1024 * 1024 + 1];
        mockMvc.perform(multipart("/api/submissions")
                        .file(new MockMultipartFile("file", "large.pdf", "application/pdf", tooLarge))
                        .param("studentId", student.getId().toString())
                        .param("assignmentId", assignment.getId().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("File must not exceed 10 MB"));

        mockMvc.perform(multipart("/api/submissions")
                        .file(new MockMultipartFile("file", "fake.pdf", "application/pdf", "not a PDF".getBytes()))
                        .param("studentId", student.getId().toString())
                        .param("assignmentId", assignment.getId().toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("do not match")));
    }

    @Test
    void lateSubmissionIsMarkedLate() throws Exception {
        assignment = assignmentRepository.saveAndFlush(createAssignment(LocalDate.now().minusDays(1)));

        createSubmission(student.getId(), assignment.getId(), pdfFile())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("LATE"));
    }

    @Test
    void duplicateCreateIsRejectedAndPutResubmitsAndReplacesTheFile() throws Exception {
        JsonNode created = createSubmission(student.getId(), assignment.getId(), pdfFile())
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString()
                .transform(this::readJson);

        long id = created.get("id").asLong();
        String oldFileName = created.get("fileName").asText();
        Path uploadRoot = Path.of(uploadDirectory).toAbsolutePath().normalize();
        assertTrue(Files.isRegularFile(uploadRoot.resolve(oldFileName)));

        mockMvc.perform(multipart("/api/submissions")
                        .file(pdfFile())
                        .param("studentId", student.getId().toString())
                        .param("assignmentId", assignment.getId().toString()))
                .andExpect(status().isConflict());

        mockMvc.perform(multipart("/api/submissions/{id}", id)
                        .file(new MockMultipartFile("file", "resubmission.pdf", "application/pdf",
                                "%PDF-1.7\nUpdated document".getBytes()))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileName").value(org.hamcrest.Matchers.not(oldFileName)))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        assertFalse(Files.exists(uploadRoot.resolve(oldFileName)));
    }

    @Test
    void deleteRemovesTheSubmissionAndStoredFile() throws Exception {
        JsonNode created = createSubmission(student.getId(), assignment.getId(), pdfFile())
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString()
                .transform(this::readJson);

        long id = created.get("id").asLong();
        Path storedFile = Path.of(uploadDirectory).toAbsolutePath().normalize()
                .resolve(created.get("fileName").asText());
        assertTrue(Files.isRegularFile(storedFile));

        mockMvc.perform(delete("/api/submissions/{id}", id))
                .andExpect(status().isNoContent());

        assertFalse(Files.exists(storedFile));
        mockMvc.perform(get("/api/submissions/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void pdfDocAndDocxFilesAreAcceptedByTheStorageValidator() throws Exception {
        String pdfName = fileStorageService.store(pdfFile());
        String docName = fileStorageService.store(
                new MockMultipartFile("file", "assignment.doc", "application/msword", VALID_DOC));
        String docxName = fileStorageService.store(
                new MockMultipartFile("file", "assignment.docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        validDocx()));

        fileStorageService.delete(pdfName);
        fileStorageService.delete(docName);
        fileStorageService.delete(docxName);
    }

    private org.springframework.test.web.servlet.ResultActions createSubmission(
            Long studentId,
            Long assignmentId,
            MockMultipartFile file) throws Exception {
        return mockMvc.perform(multipart("/api/submissions")
                .file(file)
                .param("studentId", studentId.toString())
                .param("assignmentId", assignmentId.toString()));
    }

    private Assignment createAssignment(LocalDate deadline) {
        Assignment newAssignment = new Assignment();
        newAssignment.setTitle("Submission test " + UUID.randomUUID());
        newAssignment.setDescription("Assignment created for submission integration tests");
        newAssignment.setSubject("Computer Science");
        newAssignment.setAssignedDate(deadline.isBefore(LocalDate.now())
                ? deadline.minusDays(7)
                : LocalDate.now());
        newAssignment.setDeadline(deadline);
        return assignmentRepository.saveAndFlush(newAssignment);
    }

    private MockMultipartFile pdfFile() {
        return new MockMultipartFile("file", "assignment.pdf", "application/pdf", VALID_PDF);
    }

    private byte[] validDocx() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(output)) {
            zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zip.write("<Types/>".getBytes());
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write("<document/>".getBytes());
            zip.closeEntry();
        }
        return output.toByteArray();
    }

    private boolean isDirectoryEmpty(Path directory) throws Exception {
        try (var files = Files.list(directory)) {
            return files.findAny().isEmpty();
        }
    }

    private JsonNode readJson(String body) {
        try {
            return objectMapper.readTree(body);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not parse submission response", exception);
        }
    }
}
