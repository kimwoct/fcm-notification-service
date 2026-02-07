package com.octopus.scenario.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.octopus.scenario.dto.FacilityDto;
import com.octopus.scenario.util.DigiSig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Client for syncing facility data from Prestige ERP LSTITM table
 * Queries facilities where LST_ID corresponds to "院舍" (nursing homes)
 */
@Component
public class FacilitySyncClient {

    @Value("${facility.sync.api.url}")
    private String apiUrl;

    @Value("${prestige.erp.api.private.key}")
    private String privateKeyHex;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public FacilitySyncClient() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Query LSTITM table for facilities where LST_ID corresponds to "院舍"
     * @return List of FacilityDto objects
     * @throws Exception if API call fails
     */
    public List<FacilityDto> queryFacilities() throws Exception {
        String sql = "SELECT * FROM LSTITM WHERE LST_ID=(SELECT ID FROM LST WHERE LSTNM='院舍')";

        return executeQuery(sql);
    }

    /**
     * Execute a SQL query against Prestige ERP API for facility data
     * @param sql the SQL query to execute
     * @return List of FacilityDto objects
     * @throws Exception if query fails
     */
    public List<FacilityDto> executeQuery(String sql) throws Exception {
        // Generate signature
        String signature = generateSignature(sql);

        // Prepare request
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.set("sgn", signature);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("query", sql);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

        // Print curl command for debugging
        printCurlCommand(apiUrl, headers, body);

        // Execute request
        ResponseEntity<String> response = restTemplate.exchange(
            apiUrl,
            HttpMethod.POST,
            request,
            String.class
        );

        if (response.getStatusCode() != HttpStatus.OK) {
            throw new RuntimeException("Prestige ERP API returned status: " + response.getStatusCode());
        }

        // Parse response
        String responseBody = response.getBody();
        if (responseBody == null || responseBody.isEmpty()) {
            throw new RuntimeException("Empty response from Prestige ERP API");
        }

        // Remove UTF-8 BOM if present (some APIs add it)
        responseBody = responseBody.replace("\uFEFF", "");
        responseBody = responseBody.trim();

        // Parse the tabular JSON response format: {"Error":[], "Header":[...], "Data":[[...], [...]]}
        JsonNode root = objectMapper.readTree(responseBody);

        // Check for errors
        JsonNode errorNode = root.get("Error");
        if (errorNode != null && errorNode.isArray() && errorNode.size() > 0) {
            StringBuilder errorMsg = new StringBuilder("Prestige ERP API returned errors: ");
            errorNode.forEach(e -> errorMsg.append(e.asText()).append("; "));
            throw new RuntimeException(errorMsg.toString());
        }

        // Get data rows
        JsonNode dataNode = root.get("Data");
        if (dataNode == null || !dataNode.isArray()) {
            return new ArrayList<>();
        }

        // Convert tabular data to FacilityDto objects
        List<FacilityDto> result = new ArrayList<>();
        // Column indices based on LSTITM table structure
        final int ID = 0, LST_ID = 1, LST1 = 2, LST2 = 3, LST3 = 4, LST4 = 5,
                  LST5 = 6, LST6 = 7, LST7 = 8, LST8 = 9, LST9 = 10, LST10 = 11, LST11 = 12;

        for (JsonNode row : dataNode) {
            try {
                if (row.size() < 13) continue; // Skip incomplete rows

                FacilityDto dto = new FacilityDto();
                dto.setId(getStringValue(row, ID));
                dto.setLstId(getStringValue(row, LST_ID));
                dto.setLst1(getStringValue(row, LST1));
                dto.setLst2(getStringValue(row, LST2));
                dto.setLst3(getStringValue(row, LST3));
                dto.setLst4(getStringValue(row, LST4));
                dto.setLst5(getStringValue(row, LST5));
                dto.setLst6(getStringValue(row, LST6));
                dto.setLst7(getStringValue(row, LST7));
                dto.setLst8(getStringValue(row, LST8));
                dto.setLst9(getStringValue(row, LST9));
                dto.setLst10(getStringValue(row, LST10));
                dto.setLst11(getStringValue(row, LST11));

                // Only add facilities with valid LST1 names
                if (dto.getFacilityName() != null && !dto.getFacilityName().trim().isEmpty()) {
                    result.add(dto);
                }
            } catch (Exception e) {
                System.err.println("Error parsing facility row: " + e.getMessage());
                // Continue with next row
            }
        }

        return result;
    }

    private String getStringValue(JsonNode row, int index) {
        if (index >= row.size()) return null;
        JsonNode node = row.get(index);
        return (node == null || node.isNull()) ? null : node.asText();
    }

    /**
     * Generate ECDSA signature for API authentication using DigiSig utility
     * @param message the message to sign (SQL query)
     * @return Base64-encoded signature
     * @throws Exception if signature generation fails
     */
    private String generateSignature(String message) throws Exception {
        DigiSig digiSig = DigiSig.getInstance();
        return digiSig.sign(message);
    }

    /**
     * Print curl command for debugging facility API calls
     */
    private void printCurlCommand(String url, HttpHeaders headers, MultiValueMap<String, String> body) {
        StringBuilder curl = new StringBuilder();
        curl.append("[CURL_FACILITY_DEBUG] curl -X POST \\\n");
        curl.append("  ").append(url).append(" \\\n");

        // Add headers
        headers.forEach((key, values) -> {
            values.forEach(value -> {
                curl.append("  -H '").append(key).append(": ").append(value).append("' \\\n");
            });
        });

        // Add body
        StringBuilder bodyParams = new StringBuilder();
        body.forEach((key, values) -> {
            values.forEach(value -> {
                if (bodyParams.length() > 0) {
                    bodyParams.append("&");
                }
                bodyParams.append(key).append("=").append(encodeUrl(value));
            });
        });
        curl.append("  -d '").append(bodyParams).append("'");

        System.out.println(curl.toString());
    }

    /**
     * URL encode a string for curl command
     */
    private String encodeUrl(String value) {
        if (value == null) {
            return "";
        }
        try {
            return java.net.URLEncoder.encode(value, "UTF-8");
        } catch (Exception e) {
            return value;
        }
    }
}