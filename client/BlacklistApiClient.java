package com.octopus.scenario.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.octopus.scenario.dto.BlacklistDTO;
import com.octopus.scenario.util.DigiSig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@Component
public class BlacklistApiClient {

    @Value("${blacklist.api.url:http://uat_prestige.mrlsystem.com/qapi.php}")
    private String apiUrl;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public BlacklistApiClient() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    public List<BlacklistDTO> fetchBlacklist() throws Exception {
        String sql = "SELECT * FROM zz_cusbklst";
        return executeQuery(sql);
    }

    private List<BlacklistDTO> executeQuery(String sql) throws Exception {
        System.out.println("[BLACKLIST API] ===== executeQuery START =====");
        System.out.println("[BLACKLIST API] SQL: " + sql);

        String signature = generateSignature(sql);
        System.out.println("[BLACKLIST API] Generated signature: " + signature);
        System.out.println("[BLACKLIST API] API URL: " + apiUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.set("sgn", signature);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("query", sql);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

        // Print curl command for debugging
        printCurlCommand(apiUrl, headers, body);

        ResponseEntity<String> response = restTemplate.exchange(
            apiUrl,
            HttpMethod.POST,
            request,
            String.class
        );

        System.out.println("[BLACKLIST API] HTTP Status: " + response.getStatusCode());

        if (response.getStatusCode() != HttpStatus.OK) {
            throw new RuntimeException("Blacklist API returned status: " + response.getStatusCode());
        }

        String responseBody = response.getBody();
        if (responseBody == null || responseBody.isEmpty()) {
            throw new RuntimeException("Empty response from Blacklist API");
        }

        System.out.println("[BLACKLIST API] Response Body Length: " + responseBody.length());

        responseBody = responseBody.replace("\uFEFF", "");
        responseBody = responseBody.trim();

        System.out.println("[BLACKLIST API] Response after BOM removal length: " + responseBody.length());

        JsonNode root = objectMapper.readTree(responseBody);

        System.out.println("[BLACKLIST API] ===== PARSED JSON STRUCTURE =====");
        System.out.println("[BLACKLIST API] Root node type: " + root.getNodeType());
        System.out.println("[BLACKLIST API] Full JSON: " + root.toString());

        JsonNode errorNode = root.get("Error");
        System.out.println("[BLACKLIST API] Error node exists: " + (errorNode != null));
        System.out.println("[BLACKLIST API] Error node type: " + (errorNode != null ? errorNode.getNodeType() : "null"));
        if (errorNode != null) {
            System.out.println("[BLACKLIST API] Error node size: " + errorNode.size());
            System.out.println("[BLACKLIST API] Error node content: " + errorNode.toString());
            if (errorNode.isArray() && errorNode.size() > 0) {
                StringBuilder errorMsg = new StringBuilder("Blacklist API returned errors: ");
                errorNode.forEach(e -> errorMsg.append(e.asText()).append("; "));
                throw new RuntimeException(errorMsg.toString());
            }
        }

        JsonNode headerNode = root.get("Header");
        System.out.println("[BLACKLIST API] Header node exists: " + (headerNode != null));
        System.out.println("[BLACKLIST API] Header node type: " + (headerNode != null ? headerNode.getNodeType() : "null"));
        if (headerNode != null) {
            System.out.println("[BLACKLIST API] Header array size: " + headerNode.size());
            System.out.println("[BLACKLIST API] Headers: " + headerNode.toString());
        }

        JsonNode dataNode = root.get("Data");
        System.out.println("[BLACKLIST API] Data node exists: " + (dataNode != null));
        System.out.println("[BLACKLIST API] Data node type: " + (dataNode != null ? dataNode.getNodeType() : "null"));
        if (dataNode == null || !dataNode.isArray()) {
            System.out.println("[BLACKLIST API] Data node is null or not an array. Returning empty list.");
            return new ArrayList<>();
        }

        System.out.println("[BLACKLIST API] Data array size: " + dataNode.size());

        if (dataNode.size() > 0) {
            JsonNode firstRow = dataNode.get(0);
            System.out.println("[BLACKLIST API] ===== FIRST ROW BREAKDOWN =====");
            System.out.println("[BLACKLIST API] First row size: " + firstRow.size());
            System.out.println("[BLACKLIST API] First row content: " + firstRow.toString());
            System.out.println("[BLACKLIST API] First row element breakdown:");
            for (int i = 0; i < firstRow.size(); i++) {
                JsonNode element = firstRow.get(i);
                String value = (element == null || element.isNull()) ? "NULL" : element.asText();
                System.out.println("[BLACKLIST API]   Column[" + i + "] Type: " + (element != null ? element.getNodeType() : "null") + ", Value: " + value);
            }
        } else {
            System.out.println("[BLACKLIST API] Data array is empty (size = 0)");
        }

        List<BlacklistDTO> result = new ArrayList<>();
        final int ID = 0, CUS = 1, USN_ID = 2, USN_NO = 3, NAME = 4, RMK = 5, CREATED_DATE = 6, CREATED_BY = 7, GRADE = 8;
        int processedCount = 0;
        int skippedCount = 0;
        int errorCount = 0;

        for (JsonNode row : dataNode) {
            System.out.println("[BLACKLIST API] ===== PROCESSING ROW " + (processedCount + skippedCount + errorCount + 1) + " =====");
            System.out.println("[BLACKLIST API] Row size: " + row.size());
            System.out.println("[BLACKLIST API] Row content: " + row.toString());

            if (row.size() < 9) {
                System.out.println("[BLACKLIST API] !!! SKIPPING ROW - Size < 9 (expected 9, got " + row.size() + ") !!!");
                System.out.println("[BLACKLIST API] Row elements:");
                for (int i = 0; i < row.size(); i++) {
                    JsonNode element = row.get(i);
                    String value = (element == null || element.isNull()) ? "NULL" : element.asText();
                    System.out.println("[BLACKLIST API]   Index " + i + ": " + value);
                }
                skippedCount++;
                continue;
            }

            try {
                System.out.println("[BLACKLIST API] Extracting fields from row:");
                System.out.println("[BLACKLIST API]   ID (idx 0): " + getStringValue(row, 0));
                System.out.println("[BLACKLIST API]   CUS (idx 1): " + getStringValue(row, 1));
                System.out.println("[BLACKLIST API]   USN_ID (idx 2): " + getStringValue(row, 2));
                System.out.println("[BLACKLIST API]   USN_NO (idx 3): " + getStringValue(row, 3));
                System.out.println("[BLACKLIST API]   NAME (idx 4): " + getStringValue(row, 4));
                System.out.println("[BLACKLIST API]   RMK (idx 5): " + getStringValue(row, 5));
                System.out.println("[BLACKLIST API]   CREATED_DATE (idx 6): " + getStringValue(row, 6));
                System.out.println("[BLACKLIST API]   CREATED_BY (idx 7): " + getStringValue(row, 7));
                System.out.println("[BLACKLIST API]   GRADE (idx 8): " + getStringValue(row, 8));

                BlacklistDTO dto = new BlacklistDTO();
                dto.setId(getStringValue(row, ID));
                dto.setCus(getStringValue(row, CUS));
                dto.setUsnId(getStringValue(row, USN_ID));
                dto.setUsnNo(getStringValue(row, USN_NO));
                dto.setName(getStringValue(row, NAME));
                dto.setRmk(getStringValue(row, RMK));
                dto.setCreatedDate(getStringValue(row, CREATED_DATE));
                dto.setCreatedBy(getStringValue(row, CREATED_BY));
                dto.setGrade(getStringValue(row, GRADE));

                result.add(dto);
                processedCount++;
                System.out.println("[BLACKLIST API] ✓ DTO Created - CUS: " + dto.getCus());
            } catch (Exception e) {
                System.err.println("[BLACKLIST ERROR] Exception parsing row: " + e.getMessage());
                e.printStackTrace();
                errorCount++;
            }
        }

        System.out.println("[BLACKLIST API] ===== PARSING COMPLETE =====");
        System.out.println("[BLACKLIST API] Total rows processed: " + (processedCount + skippedCount + errorCount));
        System.out.println("[BLACKLIST API] Successfully parsed: " + processedCount);
        System.out.println("[BLACKLIST API] Skipped: " + skippedCount);
        System.out.println("[BLACKLIST API] Errors: " + errorCount);
        System.out.println("[BLACKLIST API] Final result size: " + result.size());
        System.out.println("[BLACKLIST API] CUS codes: " + result.stream()
                .map(BlacklistDTO::getCus)
                .filter(c -> c != null && !c.isEmpty())
                .collect(java.util.stream.Collectors.joining(", ")));
        System.out.println("[BLACKLIST API] ===== executeQuery END =====");

        return result;
    }

    private String getStringValue(JsonNode row, int index) {
        if (index >= row.size()) return null;
        JsonNode node = row.get(index);
        return (node == null || node.isNull()) ? null : node.asText();
    }

    private String generateSignature(String message) throws Exception {
        DigiSig digiSig = DigiSig.getInstance();
        return digiSig.sign(message);
    }

    /**
     * Print curl command for debugging ERP API calls
     */
    private void printCurlCommand(String url, HttpHeaders headers, MultiValueMap<String, String> body) {
        StringBuilder curl = new StringBuilder();
        curl.append("[CURL_DEBUG] curl -X POST \\\n");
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
