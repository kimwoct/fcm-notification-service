package com.octopus.scenario.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.octopus.scenario.dto.DuplicateCheckResultDTO;
import com.octopus.scenario.dto.OrdDto;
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
 * Client for Prestige ERP API integration
 * Handles authentication via digital signature and query execution
 */
@Component
public class PrestigeErpClient {

    @Value("${prestige.erp.api.url}")
    private String apiUrl;

    @Value("${prestige.erp.api.private.key}")
    private String privateKeyHex;

    // Customer code 071: This customer doesn't want the same person working multiple duties per day
    // When both the existing duty and new duty have customer code 071, apply extended buffer
    private static final String CUSTOMER_CODE_071 = "071";
    private static final int BUFFER_MINUTES_071 = 360; // 6 hours buffer for code 071
    
    // Default travel time buffer between duties (standard commute time)
    private static final int DEFAULT_BUFFER_MINUTES = 60;
    
    // Zero buffer minutes - used when address matches specific condition (no travel time needed)
    private static final int ZERO_BUFFER_MINUTES = 0;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public PrestigeErpClient() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Query ORD table for unassigned duties
     * @return List of OrdDto objects
     * @throws Exception if API call fails
     */
    public List<OrdDto> queryUnassignedDuties() throws Exception {
        String sql = "SELECT ID, CUSCN, CUSEN, QUOITM_ITEM_CODE, QUOITM_GRADE, " +
                    "CUSADDR, CUSDIST, CUSCONT, CUSTEL, CUSPAYTERM, " +
                    "CUSFLOR, DEST, RDT, CUSPONO, CUSRMK, JOBRMK, " +
                    "`DATE`, TMEFM, TMETO, HRS, AMT, QUOITM_SALES_TME_PRI, " +
                    "QUOITM_COST_TME_PRI, QUOITM_TME_UNIT, QUOITM_MIN_HR, " +
                    "SUB_TTL, USN_ID, CREATED_DATE, CREATE_BY, REVISED_DATE, " +
                    "REVISED_BY, VOD, QUOITM_HRS, MTMEAS, MTMEAE, " +
                    "MTMEBS, MTMEBE, MTMECS, MTMECE, MTMEDS, MTMEDE " +
                    "FROM ORD " +
                    "WHERE USN_ID = '' " +
                    "AND VOD = 'FALSE' " +
                    "AND `DATE` >= CURDATE() + INTERVAL 1 DAY " +
                    "AND `DATE` < CURDATE() + INTERVAL 1 MONTH";

        return executeQuery(sql);
    }

    /**
     * Execute a SQL query against Prestige ERP API
     * @param sql the SQL query to execute
     * @return List of OrdDto objects
     * @throws Exception if query fails
     */
    public List<OrdDto> executeQuery(String sql) throws Exception {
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
        // The BOM might appear as \uFEFF or as bytes [0xEF, 0xBB, 0xBF]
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

        // Convert tabular data to OrdDto objects
        List<OrdDto> result = new ArrayList<>();
        // Column indices based on the SQL query
        final int ID = 0, CUSCN = 1, CUSEN = 2, QUOITM_ITEM_CODE = 3, QUOITM_GRADE = 4,
                  CUSADDR = 5, CUSDIST = 6, CUSCONT = 7, CUSTEL = 8, CUSPAYTERM = 9,
                  CUSFLOR = 10, DEST = 11, RDT = 12, CUSPONO = 13, CUSRMK = 14,
                  JOBRMK = 15, DATE = 16, TMEFM = 17, TMETO = 18, HRS = 19, AMT = 20,
                  QUOITM_SALES_TME_PRI = 21, QUOITM_COST_TME_PRI = 22, QUOITM_TME_UNIT = 23,
                  QUOITM_MIN_HR = 24, SUB_TTL = 25, USN_ID = 26, CREATED_DATE = 27,
                  CREATE_BY = 28, REVISED_DATE = 29, REVISED_BY = 30, VOD = 31,
                  QUOITM_HRS = 32, MTMEAS = 33, MTMEAE = 34, MTMEBS = 35, MTMEBE = 36,
                  MTMECS = 37, MTMECE = 38, MTMEDS = 39, MTMEDE = 40;

        for (JsonNode row : dataNode) {
            try {
                if (row.size() < 41) continue; // Skip incomplete rows

                OrdDto dto = new OrdDto();
                dto.setId(getStringValue(row, ID));
                dto.setCustomerNameZh(getStringValue(row, CUSCN));
                dto.setCustomerNameEn(getStringValue(row, CUSEN));
                dto.setItemCode(getStringValue(row, QUOITM_ITEM_CODE));
                dto.setGrade(getStringValue(row, QUOITM_GRADE));
                dto.setCustomerAddress(getStringValue(row, CUSADDR));
                dto.setCustomerDistrict(getStringValue(row, CUSDIST));
                dto.setCustomerContact(getStringValue(row, CUSCONT));
                dto.setCustomerTel(getStringValue(row, CUSTEL));
                dto.setPaymentTerm(getStringValue(row, CUSPAYTERM));
                dto.setCustomerFloor(getStringValue(row, CUSFLOR));
                dto.setDestination(getStringValue(row, DEST));
                dto.setRdt(getStringValue(row, RDT));
                dto.setCustomerPoNumber(getStringValue(row, CUSPONO));
                dto.setCustomerRemark(getStringValue(row, CUSRMK));
                dto.setJobRemark(getStringValue(row, JOBRMK));
                dto.setDate(getStringValue(row, DATE));
                dto.setTimeFrom(getStringValue(row, TMEFM));
                dto.setTimeTo(getStringValue(row, TMETO));
                dto.setHours(getBigDecimalValue(row, HRS));
                dto.setAmount(getBigDecimalValue(row, AMT));
                dto.setSalesTimePrice(getBigDecimalValue(row, QUOITM_SALES_TME_PRI));
                dto.setCostTimePrice(getBigDecimalValue(row, QUOITM_COST_TME_PRI));
                dto.setTimeUnit(getStringValue(row, QUOITM_TME_UNIT));
                dto.setMinHours(getBigDecimalValue(row, QUOITM_MIN_HR));
                dto.setSubtotal(getBigDecimalValue(row, SUB_TTL));
                dto.setAssignedUserId(getStringValue(row, USN_ID));
                dto.setCreatedDate(getStringValue(row, CREATED_DATE));
                dto.setCreateBy(getStringValue(row, CREATE_BY));
                dto.setRevisedDate(getStringValue(row, REVISED_DATE));
                dto.setRevisedBy(getStringValue(row, REVISED_BY));
                dto.setVod(getStringValue(row, VOD));
                dto.setQuotedHours(getBigDecimalValue(row, QUOITM_HRS));
                dto.setMeasurementStart(getStringValue(row, MTMEAS));
                dto.setMeasurementEnd(getStringValue(row, MTMEAE));
                dto.setMeasurementBStart(getStringValue(row, MTMEBS));
                dto.setMeasurementBEnd(getStringValue(row, MTMEBE));
                dto.setMeasurementCStart(getStringValue(row, MTMECS));
                dto.setMeasurementCEnd(getStringValue(row, MTMECE));
                dto.setMeasurementDStart(getStringValue(row, MTMEDS));
                dto.setMeasurementDEnd(getStringValue(row, MTMEDE));

                result.add(dto);
            } catch (Exception e) {
                System.err.println("Error parsing ORD row: " + e.getMessage());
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

    private java.math.BigDecimal getBigDecimalValue(JsonNode row, int index) {
        if (index >= row.size()) return null;
        JsonNode node = row.get(index);
        if (node == null || node.isNull()) return null;
        String value = node.asText();
        if (value == null || value.isEmpty()) return null;

        try {
            return new java.math.BigDecimal(value);
        } catch (NumberFormatException e) {
            // Handle time values like "00:00" or other non-numeric strings
            if (value.contains(":")) {
                // Extract the numeric part before the colon or convert time to decimal hours
                String[] parts = value.split(":");
                if (parts.length >= 2) {
                    try {
                        int hours = Integer.parseInt(parts[0]);
                        int minutes = Integer.parseInt(parts[1]);
                        // Convert to decimal hours (e.g., "08:30" -> 8.5)
                        return java.math.BigDecimal.valueOf(hours + minutes / 60.0);
                    } catch (NumberFormatException ex) {
                        return null;
                    }
                }
            }
            return null;
        }
    }

    /**
     * Generate ECDSA signature for API authentication using DigiSig utility
     * @param message the message to sign (SQL query)
     * @return Base64-encoded signature
     * @throws Exception if signature generation fails
     */
    private String generateSignature(String message) throws Exception {
        // Use the DigiSig utility which is already configured with the private key
        // DigiSig handles ECDSA secp256k1 signature with SHA-256
        DigiSig digiSig = DigiSig.getInstance();
        return digiSig.sign(message);
    }

    /**
     * Note: The DigiSig class is a singleton that uses Bouncy Castle for ECDSA secp256k1.
     * It's already configured with the private key in its PrivKey constant.
     *
     * If you need to use a different private key, you can either:
     * 1. Modify DigiSig.java to accept the key as a parameter
     * 2. Create a custom signing method here using Bouncy Castle directly
     *
     * For production, ensure DigiSig.java is properly configured with your private key.
     */

    /**
     * Check for duplicate duty assignments in the ERP system
     * This method queries the ORD table to find overlapping time slots for a given user
     * 
     * Logic:
     * - Excludes voided orders (VOD != "true")
     * - Excludes the current order being checked (ID != ordId)
     * - Filters by assigned user (USN_ID)
     * - Applies time buffers based on address and customer code
     * - Customer code 071 gets extended buffer (6 hours) to prevent same-day multiple duties
     * 
     * @param ordId The order ID to exclude from check (current order)
     * @param startDate Start date/time in format yyyy-MM-dd HH:mm:ss
     * @param endDate End date/time in format yyyy-MM-dd HH:mm:ss
     * @param addr Address for buffer calculation
     * @param cusName Customer name for code 071 check (extracts code from position 2-4)
     * @param usnId User/Staff ID to check for duplicates
     * @return List of DuplicateCheckResultDTO containing any duplicate assignments found
     * @throws Exception if API call fails
     */
    public List<DuplicateCheckResultDTO> checkForDuplicates(String ordId, String startDate, 
            String endDate, String addr, String cusName, String usnId) throws Exception {
        
        String sql = buildDuplicateCheckQuery(ordId, startDate, endDate, addr, cusName, usnId);
        return executeDuplicateCheckQuery(sql);
    }

    /**
     * Build the SQL query for duplicate checking with proper parameter substitution
     */
    private String buildDuplicateCheckQuery(String ordId, String startDate, String endDate, 
            String addr, String cusName, String usnId) {
        
        // Escape parameters to prevent SQL injection
        String escapedOrdId = escapeSqlString(ordId);
        String escapedStartDate = escapeSqlString(startDate);
        String escapedEndDate = escapeSqlString(endDate);
        String escapedAddr = escapeSqlString(addr);
        String escapedCusName = escapeSqlString(cusName);
        String escapedUsnId = escapeSqlString(usnId);
        
        // Extract customer code from cusName (positions 2-4, 3 characters)
        // This follows the pattern: SUBSTRING(CUSCN, 2, 3) and SUBSTRING(cusName, 2, 3)
        String customerCode = "";
        if (cusName != null && cusName.length() >= 4) {
            customerCode = cusName.substring(1, 4); // Java substring is 0-indexed, end index is exclusive
        }
        
        // Build the query with hardcoded buffer values
        // Using String.format for readability, with proper escaping
        String sql = String.format(
            "SELECT USN_NO, NAME, CUSCN, DATE, TMEFM, TMETO, QUOITM_ITEM_CODE " +
            "FROM (" +
            "    SELECT USN_NO, NAME, CUSCN, DATE, TMEFM, TMETO, QUOITM_ITEM_CODE, " +
            "        (CONCAT(DATE, \" \", TMEFM, \":00\") - INTERVAL " +
            "            (CASE WHEN CUSADDR = \"%s\" THEN %d ELSE %d END) MINUTE) SDTE, " +
            "        (CONCAT( " +
            "            (CASE WHEN TMEFM > TMETO THEN (DATE + INTERVAL 1 DAY) ELSE DATE END), " +
            "            \" \", TMETO, \":00\") + INTERVAL " +
            "            (CASE " +
            "                WHEN SUBSTRING(CUSCN, 2, 3) = \"%s\" AND SUBSTRING(\"%s\", 2, 3) = \"%s\" THEN %d " +
            "                WHEN CUSADDR = \"%s\" THEN %d " +
            "                ELSE %d " +
            "            END) MINUTE) EDTE, " +
            "        CUSADDR " +
            "    FROM ORD " +
            "    WHERE USN_ID = \"%s\" " +
            "    AND NOT(VOD = \"true\") " +
            "    AND NOT(ID = \"%s\") " +
            "    ORDER BY DATE, TMEFM " +
            ") P " +
            "WHERE (SDTE < \"%s\" AND EDTE > \"%s\") " +
            "OR (SDTE = \"%s\" AND EDTE = \"%s\" AND \"%s\" = \"%s\")",
            escapedAddr, ZERO_BUFFER_MINUTES, DEFAULT_BUFFER_MINUTES,
            CUSTOMER_CODE_071, escapedCusName, CUSTOMER_CODE_071, BUFFER_MINUTES_071,
            escapedAddr, ZERO_BUFFER_MINUTES, DEFAULT_BUFFER_MINUTES,
            escapedUsnId, escapedOrdId,
            escapedEndDate, escapedStartDate,
            escapedStartDate, escapedEndDate, escapedStartDate, escapedEndDate
        );
        
        return sql;
    }

    /**
     * Escape SQL string to prevent injection attacks
     * Replaces dangerous characters with safe equivalents
     */
    private String escapeSqlString(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("'", "\\'")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }

    /**
     * Execute duplicate check query and parse results
     */
    private List<DuplicateCheckResultDTO> executeDuplicateCheckQuery(String sql) throws Exception {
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

        // Remove UTF-8 BOM if present
        responseBody = responseBody.replace("\uFEFF", "");
        responseBody = responseBody.trim();

        // Parse the tabular JSON response format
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

        // Convert tabular data to DuplicateCheckResultDTO objects
        List<DuplicateCheckResultDTO> result = new ArrayList<>();
        // Column indices: USN_NO=0, NAME=1, CUSCN=2, DATE=3, TMEFM=4, TMETO=5, QUOITM_ITEM_CODE=6
        final int USN_NO = 0, NAME = 1, CUSCN = 2, DATE = 3, TMEFM = 4, TMETO = 5, QUOITM_ITEM_CODE = 6;

        for (JsonNode row : dataNode) {
            try {
                if (row.size() < 7) continue; // Skip incomplete rows

                DuplicateCheckResultDTO dto = new DuplicateCheckResultDTO();
                dto.setUsnNo(getStringValue(row, USN_NO));
                dto.setName(getStringValue(row, NAME));
                dto.setCuscn(getStringValue(row, CUSCN));
                dto.setDate(getStringValue(row, DATE));
                dto.setTimeFrom(getStringValue(row, TMEFM));
                dto.setTimeTo(getStringValue(row, TMETO));
                dto.setItemCode(getStringValue(row, QUOITM_ITEM_CODE));

                result.add(dto);
            } catch (Exception e) {
                System.err.println("Error parsing duplicate check row: " + e.getMessage());
                // Continue with next row
            }
        }

        return result;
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

    /**
     * Update ORD table with worker assignment information
     * This method executes an UPDATE SQL query to assign a worker to an order
     *
     * @param ordId The ORD ID to update
     * @param usnId The staff/user ID
     * @param usnNo The staff number
     * @param name The staff name
     * @param revisedBy The user who triggered this update (name_zh)
     * @return true if update was successful, false otherwise
     * @throws Exception if API call fails
     */
    public boolean updateOrdAssignment(String ordId, String usnId, String usnNo, String name, String revisedBy) throws Exception {
        // Escape parameters to prevent SQL injection
        String escapedOrdId = escapeSqlString(ordId);
        String escapedUsnId = escapeSqlString(usnId);
        String escapedUsnNo = escapeSqlString(usnNo);
        String escapedName = escapeSqlString(name);
        String escapedRevisedBy = escapeSqlString(revisedBy != null ? revisedBy : "");

        // Build UPDATE SQL with REVISED_DATE and REVISED_BY
        String revisedDate = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String sql = String.format(
            "UPDATE ORD SET USN_ID='%s', USN_NO='%s', NAME='%s', REVISED_DATE='%s', REVISED_BY='%s' WHERE ID='%s'",
            escapedUsnId, escapedUsnNo, escapedName, revisedDate, escapedRevisedBy, escapedOrdId
        );
        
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
        
        // Remove UTF-8 BOM if present
        responseBody = responseBody.replace("\uFEFF", "");
        responseBody = responseBody.trim();
        
        // Parse the response
        JsonNode root = objectMapper.readTree(responseBody);

        // Check for errors
        JsonNode errorNode = root.get("Error");
        if (errorNode != null && errorNode.isArray() && errorNode.size() > 0) {
            // Filter out empty error messages
            StringBuilder errorMsg = new StringBuilder();
            errorNode.forEach(e -> {
                if (e != null && !e.isNull() && !e.asText().trim().isEmpty()) {
                    if (errorMsg.length() > 0) {
                        errorMsg.append("; ");
                    }
                    errorMsg.append(e.asText());
                }
            });

            if (errorMsg.length() > 0) {
                throw new RuntimeException("Prestige ERP API returned errors: " + errorMsg.toString());
            }
        }

        // For UPDATE queries, check if any rows were affected
        // The response format may vary, but typically if no errors, it succeeded
        // Log the response for debugging
        System.out.println("[ERP_UPDATE_RESPONSE] Response: " + responseBody);
        return true;
    }

    /**
     * Clear worker assignment from ORD table (for enrollment cancellation)
     * This method executes an UPDATE SQL query to remove worker assignment from an order
     *
     * @param ordId The ORD ID to update
     * @return true if update was successful, false otherwise
     * @throws Exception if API call fails
     */
    public boolean clearOrdAssignment(String ordId) throws Exception {
        // Escape parameter to prevent SQL injection
        String escapedOrdId = escapeSqlString(ordId);
        
        // Build UPDATE SQL to clear worker fields
        String sql = String.format(
            "UPDATE ORD SET USN_ID='', USN_NO='', NAME='' WHERE ID='%s'",
            escapedOrdId
        );
        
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
        
        // Remove UTF-8 BOM if present
        responseBody = responseBody.replace("\uFEFF", "");
        responseBody = responseBody.trim();
        
        // Parse the response
        JsonNode root = objectMapper.readTree(responseBody);

        // Check for errors
        JsonNode errorNode = root.get("Error");
        if (errorNode != null && errorNode.isArray() && errorNode.size() > 0) {
            // Filter out empty error messages
            StringBuilder errorMsg = new StringBuilder();
            errorNode.forEach(e -> {
                if (e != null && !e.isNull() && !e.asText().trim().isEmpty()) {
                    if (errorMsg.length() > 0) {
                        errorMsg.append("; ");
                    }
                    errorMsg.append(e.asText());
                }
            });

            if (errorMsg.length() > 0) {
                throw new RuntimeException("Prestige ERP API returned errors: " + errorMsg.toString());
            }
        }

        // For UPDATE queries, check if any rows were affected
        // The response format may vary, but typically if no errors, it succeeded
        // Log the response for debugging
        System.out.println("[ERP_CLEAR_RESPONSE] Response: " + responseBody);
        return true;
    }
}
