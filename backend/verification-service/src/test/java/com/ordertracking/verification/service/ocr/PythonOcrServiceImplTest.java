package com.ordertracking.verification.service.ocr;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ordertracking.verification.enums.DocumentType;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PythonOcrServiceImplTest {

    private final PythonOcrServiceImpl ocrService = new PythonOcrServiceImpl(null, null);
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void extractsStructuredGstFieldsReturnedByPythonService() throws Exception {
        JsonNode data = objectMapper.readTree("""
                {
                  "gstNumber": "27AAPFU0939F1ZV",
                  "legalName": "ACME FOODS PRIVATE LIMITED",
                  "tradeName": "ACME FOODS",
                  "businessAddress": "Mumbai",
                  "ignored": "not returned"
                }
                """);

        Map<String, Object> extracted = ocrService.extractStructuredFields(data, DocumentType.GST);

        assertEquals("27AAPFU0939F1ZV", extracted.get("gstNumber"));
        assertEquals("ACME FOODS PRIVATE LIMITED", extracted.get("legalName"));
        assertEquals("ACME FOODS", extracted.get("tradeName"));
        assertEquals("Mumbai", extracted.get("businessAddress"));
        assertEquals(4, extracted.size());
    }
}
