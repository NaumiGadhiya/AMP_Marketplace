package com.pwc.amp.marketplace.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pwc.amp.marketplace.audit.AuditContext;
import com.pwc.amp.marketplace.audit.AuditContextHolder;
import com.pwc.amp.marketplace.audit.AuditLogger;
import com.pwc.amp.marketplace.dto.enums.ErrorCode;
import com.pwc.amp.marketplace.dto.response.ErrorResponse;
import com.pwc.amp.marketplace.service.ClientService;
import io.micrometer.common.util.StringUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private final String apiKeyHeader;
    private final ClientService clientService;

    @Autowired
    private final ObjectMapper objectMapper =  new ObjectMapper();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // 1. REQUEST INITIALIZATION
        String requestId = UUID.randomUUID().toString();
        MDC.put("requestId", requestId);
        log.info("[AUTH-START] Authenticating request | URI: {} | Method: {}",
                request.getRequestURI(), request.getMethod());

        AuditContext auditContext = new AuditContext();
        auditContext.setRequestId(requestId);

        try {
            // 2. API KEY EXTRACTION
            String apiKey = request.getHeader(apiKeyHeader);
            auditContext.setXApiKey(apiKey != null ? maskApiKey(apiKey) : "N/A");
            auditContext.setClientId("unauthenticated");
            AuditContextHolder.setContext(auditContext);

            log.info("[AUTH] Extracted API Key: {}", maskApiKey(apiKey));

            // 3. API KEY VALIDATION
            if (StringUtils.isBlank(apiKey)) {
                log.error("[AUTH-FAIL] Missing API Key header | Header: {}", apiKeyHeader);
                handleAuthFailure(
                        request,
                        response,
                        ErrorCode.UNAUTHORIZED,
                        "API Key is missing",
                        Collections.emptyList()
                );
                return;
            }

            // 4. CLIENT AUTHENTICATION
            log.info("[AUTH] Validating API Key against client registry");
            try {
                String clientId = clientService.getClientIdByApiKey(apiKey);

                if (clientId == null) {
                    log.error("[AUTH-FAIL] Invalid API Key | Key: {}", maskApiKey(apiKey));
                    handleAuthFailure(
                            request,
                            response,
                            ErrorCode.UNAUTHORIZED,
                            "Invalid API Key",
                            Collections.emptyList()
                    );
                    return;
                }

                // 5. SUCCESSFUL AUTHENTICATION
                log.info("[AUTH-SUCCESS] Client authenticated | ClientID: {}", clientId);
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        clientId, apiKey, AuthorityUtils.NO_AUTHORITIES);
                SecurityContextHolder.getContext().setAuthentication(auth);

                auditContext.setClientId(clientId);
                AuditContextHolder.setContext(auditContext);

                // 6. REQUEST PROCEEDING
                log.info("[AUTH] Authentication successful, proceeding with request");
                filterChain.doFilter(request, response);

            } catch (BadCredentialsException ex) {
                log.error("[AUTH-FAIL] Invalid credentials | Error: {}", ex.getMessage());
                handleAuthFailure(
                        request,
                        response,
                        ErrorCode.UNAUTHORIZED,
                        "Invalid credentials",
                        Collections.emptyList()
                );
            } catch (Exception ex) {
                log.error("[AUTH-ERROR] Unexpected authentication error | Error: {}", ex.getMessage(), ex);
                handleAuthFailure(
                        request,
                        response,
                        ErrorCode.INTERNAL_ERROR,
                        "Internal authentication error",
                        Collections.singletonList(
                                ErrorResponse.ErrorDetail.builder()
                                        .code("AUTH_ERROR")
                                        .message(ex.getMessage())
                                        .build()
                        )
                );
            }

        } finally {
            // 7. CLEANUP
            log.info("[AUTH-END] Cleaning up authentication context");
            AuditContextHolder.clearContext();
            MDC.remove("requestId");
        }
    }

    private void handleAuthFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            ErrorCode errorCode,
            String errorMessage,
            List<ErrorResponse.ErrorDetail> errorDetails) throws IOException {

        String requestId = MDC.get("requestId");

        // Write standardized error response
        ErrorResponse errorResponse = ErrorResponse.builder()
//                .timestamp(Instant.now().toString())
                .requestId(requestId)
                .statusCode(errorCode.getHttpStatus().value())
                .message(errorMessage)
                .details(errorDetails)
                .build();

        response.setStatus(errorCode.getHttpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
        response.getWriter().flush();

        // Audit log
        ObjectNode errorPayload = objectMapper.createObjectNode()
                .put("authenticationStatus", "Failed")
                .put("reason", errorMessage)
                .put("errorCode", errorCode.getCode())
                .put("errorMessage", errorMessage);

        AuditLogger.log(
                request.getRequestURI(),
                "N/A_ProviderName",
                request.getMethod(),
                errorCode.getHttpStatus().value()
//                errorPayload
        );

        log.error("[AUTH-FAILURE] Request {} failed authentication | Reason: {}",
                requestId, errorMessage);
    }

    private String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.length() < 8) {
            return "********";
        }
        return apiKey.substring(0, 4) + "****" + apiKey.substring(apiKey.length() - 4);
    }
}