package com.ordertracking.verification;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ordertracking.verification.dto.OcrResult;
import com.ordertracking.verification.service.OcrService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SubmitTriggeredVerificationIntegrationTest {

    @TempDir
    static Path storageDirectory;

    @DynamicPropertySource
    static void storageLocation(DynamicPropertyRegistry registry) {
        registry.add("document.storage.location", () -> storageDirectory.toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OcrService ocrService;

    @Test
    void documentsAreVerifiedInBackgroundOnlyAfterApplicationIsSubmitted() throws Exception {
        when(ocrService.extractText(any())).thenAnswer(invocation -> {
            Thread.sleep(300);
            return OcrResult.failure("OCR service unavailable in test.");
        });

        long applicationId = createRestaurantOwnerApplication();
        List<String> documentIds = new ArrayList<>();
        for (String documentType : List.of("PAN", "GST", "FSSAI")) {
            JsonNode document = upload(applicationId, documentType);
            assertEquals("UPLOADED", document.get("status").asText());
            documentIds.add(document.get("documentId").asText());
        }

        verify(ocrService, never()).extractText(any());

        JsonNode submitted = json(mockMvc.perform(post("/verifications/{id}/submit", applicationId))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString());
        assertEquals("UNDER_REVIEW", submitted.get("status").asText());

        List<String> finalStatuses = waitForDocumentsToLeaveUnderReview(applicationId);

        assertEquals(List.of("MANUAL_REVIEW", "MANUAL_REVIEW", "MANUAL_REVIEW"), finalStatuses);
        verify(ocrService, times(3)).extractText(any());

        JsonNode application = json(mockMvc.perform(get("/verifications/{id}", applicationId))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertEquals("MANUAL_REVIEW", application.get("status").asText());

        mockMvc.perform(post("/verifications/{id}/submit", applicationId))
                .andExpect(status().isBadRequest());

        reviewerApprovesEveryDocument(applicationId, documentIds);
    }

    /*
     * Reviewer path: find the documents in the queue, open the file and the
     * review details, approve them, and the application becomes VERIFIED.
     */
    private void reviewerApprovesEveryDocument(long applicationId, List<String> documentIds) throws Exception {
        JsonNode queue = json(mockMvc.perform(get("/verifications/admin/review-queue").param("size", "100"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        List<String> queuedIds = new ArrayList<>();
        queue.get("items").forEach(item -> queuedIds.add(item.get("documentId").asText()));
        assertTrue(queuedIds.containsAll(documentIds));

        for (String documentId : documentIds) {
            byte[] file = mockMvc.perform(get("/verifications/documents/{id}/file", documentId))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", "image/png"))
                    .andReturn().getResponse().getContentAsByteArray();
            assertTrue(file.length > 0);

            JsonNode details = json(mockMvc.perform(get("/verifications/admin/documents/{id}/review-details", documentId))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString());
            assertEquals("/verifications/documents/" + documentId + "/file", details.get("fileUrl").asText());

            mockMvc.perform(post("/verifications/documents/{id}/review-decision", documentId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"decision\":\"VERIFIED\"}"))
                    .andExpect(status().isBadRequest());

            JsonNode decided = json(mockMvc.perform(post("/verifications/documents/{id}/review-decision", documentId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"decision\":\"VERIFIED\",\"reviewedBy\":\"reviewer@example.com\"}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString());
            assertEquals("VERIFIED", decided.get("status").asText());
            assertEquals("reviewer@example.com", decided.get("reviewedBy").asText());
        }

        JsonNode application = json(mockMvc.perform(get("/verifications/{id}", applicationId))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertEquals("VERIFIED", application.get("status").asText());
    }

    @Test
    void submitIsRejectedWhenRequiredDocumentsAreMissing() throws Exception {
        long applicationId = createRestaurantOwnerApplication();
        upload(applicationId, "PAN");

        String body = mockMvc.perform(post("/verifications/{id}/submit", applicationId))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("GST") && body.contains("FSSAI"));
        verify(ocrService, never()).extractText(any());
    }

    private long createRestaurantOwnerApplication() throws Exception {
        String response = mockMvc.perform(post("/verifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"authUserId\":1,\"applicantType\":\"RESTAURANT_OWNER\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json(response).get("id").asLong();
    }

    private JsonNode upload(long applicationId, String documentType) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "document", documentType.toLowerCase() + ".png", "image/png", pngBytes()
        );
        String response = mockMvc.perform(multipart("/verifications/{id}/documents", applicationId)
                        .file(file)
                        .param("documentType", documentType))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json(response);
    }

    private List<String> waitForDocumentsToLeaveUnderReview(long applicationId) throws Exception {
        long deadline = System.currentTimeMillis() + 15_000;
        while (true) {
            JsonNode documents = json(mockMvc.perform(get("/verifications/{id}/documents", applicationId))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString());
            List<String> statuses = new ArrayList<>();
            documents.forEach(document -> statuses.add(document.get("status").asText()));

            if (!statuses.contains("UNDER_REVIEW") || System.currentTimeMillis() > deadline) {
                return statuses;
            }
            Thread.sleep(100);
        }
    }

    private JsonNode json(String content) throws Exception {
        return objectMapper.readTree(content);
    }

    private byte[] pngBytes() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(20, 20, BufferedImage.TYPE_INT_RGB), "png", output);
        return output.toByteArray();
    }
}
