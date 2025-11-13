package com.pwc.amp.marketplace.audit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AuditLogger {
    private static final Logger AUDIT_LOGGER = LoggerFactory.getLogger("auditLogger");
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneOffset.UTC);

    //    private static final String CSV_HEADER = "Timestamp,LogType,RequestId,ClientId,ApiKey,Endpoint,ProviderName,HttpMethod,HttpStatus,ResponseCode";
//    private static final String AUDIT_FILE = "logs/audit.csv";
//    private static volatile boolean headerWritten = false;
//
//    static {
//        writeHeaderIfNeeded();
//    }
//
//    private static synchronized void writeHeaderIfNeeded() {
//        try {
//            File file = new File(AUDIT_FILE);
//            if (!file.exists() || file.length() == 0) {
//                try (PrintWriter writer = new PrintWriter(new FileWriter(file, true))) {
//                    writer.println(CSV_HEADER);
//                }
//                headerWritten = true;
//            }
//        } catch (IOException e) {
//            AUDIT_LOGGER.error("Failed to write CSV header", e);
//        }
//    }
    private static final String CSV_HEADER = "Timestamp,LogType,RequestId,ClientId,ApiKey,Endpoint,ProviderName,HttpMethod,HttpStatus,ResponseCode";
    private static final String AUDIT_FILE = "audit/audit.csv";
    private static volatile boolean headerWritten = false;

    static {
        writeHeaderIfNeeded();
    }

    private static synchronized void writeHeaderIfNeeded() {
        try {
            File file = new File(AUDIT_FILE);
            if (!file.exists() || file.length() == 0) {
                file.getParentFile().mkdirs();
                try (PrintWriter writer = new PrintWriter(new FileWriter(file, true))) {
                    writer.println(CSV_HEADER);
                }
            }
            headerWritten = true;
        } catch (IOException e) {
            AUDIT_LOGGER.error("Failed to write CSV header", e);
        }
    }

    /**
     * Logs an audit event in CSV format
     */
    public static void log(String internalApiEndpoint, String providerName, String httpMethod,
                           int httpStatus) {
//                           int httpStatus, JsonNode transformedResponseNode) {
        writeHeaderIfNeeded();
        AuditContext context = AuditContextHolder.getContext();
        if (context == null) {
            AUDIT_LOGGER.error("AuditContext not found. Skipping audit log for endpoint: {}",
                    internalApiEndpoint);
            return;
        }

        try {
            List<String> fields = new ArrayList<>();

            // 1. Timestamp
            fields.add(quoteCsvField(DATE_FORMATTER.format(Instant.now())));

            // 2. Log Type
            fields.add(quoteCsvField("AUDIT"));

            // 3. Request ID
            fields.add(quoteCsvField(context.getRequestId()));

            // 4. Client ID
            fields.add(quoteCsvField(context.getClientId()));

            // 5. Masked API Key
            fields.add(quoteCsvField(maskApiKey(context.getXApiKey())));

            // 6. Endpoint
            fields.add(quoteCsvField(internalApiEndpoint));

            // 7. Provider Name
            fields.add(quoteCsvField(providerName));

            // 8. HTTP Method
            fields.add(quoteCsvField(httpMethod));

            // 9. HTTP Status
            fields.add(quoteCsvField(String.valueOf(httpStatus)));

            // 10. Response Code
//            fields.add(quoteCsvField(extractResponseCode(transformedResponseNode)));

            // Join all fields with comma and log
            AUDIT_LOGGER.info(String.join(",", fields));

        } catch (Exception e) {
            AUDIT_LOGGER.error("Failed to construct audit log for request ID {}: {}",
                    context.getRequestId(), e.getMessage(), e);
        }
    }

    private static String extractResponseCode(JsonNode transformedResponseNode) {
        if (transformedResponseNode == null || !transformedResponseNode.isObject()) {
            return "";
        }

        if (transformedResponseNode.has("internalProviderCode") &&
                transformedResponseNode.get("internalProviderCode").isTextual()) {
            return transformedResponseNode.get("internalProviderCode").asText();
        }

        if (transformedResponseNode.has("status") &&
                transformedResponseNode.get("status").isTextual()) {
            return transformedResponseNode.get("status").asText();
        }

        return "";
    }

    private static String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.length() < 8) {
            return "********";
        }
        return apiKey.substring(0, 4) + "****" + apiKey.substring(apiKey.length() - 4);
    }

    /**
     * Properly formats a field for CSV output
     */
    private static String quoteCsvField(String field) {
        if (field == null) {
            return "\"\"";
        }

        // Convert empty strings to quoted empty string
        if (field.isEmpty()) {
            return "\"\"";
        }

        // Escape existing quotes and wrap in quotes if contains special characters
        if (field.contains(",") || field.contains("\"") || field.contains("\n") || field.contains("\r")) {
            return "\"" + field.replace("\"", "\"\"") + "\"";
        }

        // Return as-is if no special characters
        return field;
    }
}