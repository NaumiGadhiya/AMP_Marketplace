package com.pwc.amp.marketplace.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pwc.amp.marketplace.audit.AuditContextHolder;
import com.pwc.amp.marketplace.dto.request.*;
import com.pwc.amp.marketplace.dto.response.*;
import com.pwc.amp.marketplace.exception.GatewayException;
import com.pwc.amp.marketplace.exception.ProviderIntegrationException;
import com.pwc.amp.marketplace.mapper.request.BankRequestMapper;
import com.pwc.amp.marketplace.mapper.request.DlRequestMapper;
import com.pwc.amp.marketplace.mapper.request.McaRequestMapper;
import com.pwc.amp.marketplace.mapper.request.PanRequestMapper;
import com.pwc.amp.marketplace.mapper.response.BankResponseMapper;
import com.pwc.amp.marketplace.mapper.response.DlResponseMapper;
import com.pwc.amp.marketplace.mapper.response.McaResponseMapper;
import com.pwc.amp.marketplace.mapper.response.PanResponseMapper;
import com.pwc.amp.marketplace.service.ClientService;
import com.pwc.amp.marketplace.service.RequestIdentificationService;
import com.pwc.amp.marketplace.util.Constant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
public class LookUpController {

    private final PanRequestMapper panRequestMapper;
    private final DlRequestMapper dlRequestMapper;
    private final BankRequestMapper bankRequestMapper;
    private final McaRequestMapper mcaRequestMapper;
    private final PanResponseMapper panResponseMapper;
    private final DlResponseMapper dlResponseMapper;
    private final BankResponseMapper bankResponseMapper;
    private final McaResponseMapper mcaResponseMapper;
    private final RequestIdentificationService requestProcessingService;
    private final ClientService clientService;

    @PostMapping("/pan")
    public ResponseEntity<CommonResponse> processPan(
            @Valid @RequestBody PanRequest panRequest,
            @AuthenticationPrincipal String clientId,
            HttpServletRequest httpRequest
    ) throws GatewayException, ProviderIntegrationException {

        String requestId = MDC.get("requestId");
        String endpoint = httpRequest.getRequestURI();
        String requestType = Constant.PAN_REQUEST_TYPE;

        log.info("[START] PAN Verification Request");
        log.info("Client: {} | Endpoint: {}", clientId, endpoint);
        log.info("PAN Request: {}", panRequest);

        try {
            CommonRequest commonRequest = panRequestMapper.toCommonRequest(panRequest);
            commonRequest.setRequestId(requestId);

            CommonResponse commonResponse = requestProcessingService.processRequest(requestType, commonRequest, clientId, endpoint);

            PanResponse panResponse = panResponseMapper.toPanResponse(commonResponse);

            JsonNode dataNode = new ObjectMapper().valueToTree(panResponse);
            commonResponse.setData(dataNode);

            log.info("[SUCCESS] PAN Verification Completed");
            return ResponseEntity.ok(commonResponse);

        } catch (Exception ex) {
            log.error("[FAILED] PAN Verification Error: {}", ex.getMessage());
            throw ex;
        } finally {
            log.info("[END] PAN Verification Process");
        }
    }

    @PostMapping("/dl")
    public ResponseEntity<CommonResponse> processDl(
            @Valid @RequestBody DlRequest dlRequest,
            @AuthenticationPrincipal String clientId,
            HttpServletRequest httpRequest
    ) throws GatewayException, ProviderIntegrationException {

        String requestId = MDC.get("requestId");
        String endpoint = httpRequest.getRequestURI();
        String requestType = Constant.DL_REQUEST_TYPE;

        log.info("[START] DL Verification Request | Client: {} | Endpoint: {}", clientId, endpoint);
        log.info("Raw Request: {}", dlRequest);

        CommonRequest commonRequest = dlRequestMapper.toCommonRequest(dlRequest);
        commonRequest.setRequestId(requestId);

        CommonResponse commonResponse = requestProcessingService.processRequest(requestType, commonRequest, clientId, endpoint);

        DlResponse dlResponse = dlResponseMapper.toDlResponse(commonResponse);
        JsonNode dataNode = new ObjectMapper().valueToTree(dlResponse);
        commonResponse.setData(dataNode);

        log.info("[SUCCESS] DL Verification Completed");
        return ResponseEntity.ok(commonResponse);
    }

    @PostMapping("/bank")
    public ResponseEntity<CommonResponse> processBank(
            @Valid @RequestBody BankRequest bankRequest,
            @AuthenticationPrincipal String clientId,
            HttpServletRequest httpRequest
    ) throws GatewayException, ProviderIntegrationException {

        String requestId = MDC.get("requestId");
        String endpoint = httpRequest.getRequestURI();
        String requestType = Constant.BANK_REQUEST_TYPE;

        log.info("[START] Bank Verification Request | Client: {} | Endpoint: {}", clientId, endpoint);
        log.info("Raw Request: {}", bankRequest);

        CommonRequest commonRequest = bankRequestMapper.toCommonRequest(bankRequest);
        commonRequest.setRequestId(requestId);

        CommonResponse commonResponse = requestProcessingService.processRequest(requestType, commonRequest, clientId, endpoint);

        BankResponse bankResponse = bankResponseMapper.toBankResponse(commonResponse);
        JsonNode dataNode = new ObjectMapper().valueToTree(bankResponse);
        commonResponse.setData(dataNode);

        log.info("[SUCCESS] Bank Verification Completed");
        return ResponseEntity.ok(commonResponse);
    }

    @PostMapping("/mca")
    public ResponseEntity<CommonResponse> processMca(
            @Valid @RequestBody McaRequest mcaRequest,
            @AuthenticationPrincipal String clientId,
            HttpServletRequest httpRequest
    ) throws GatewayException, ProviderIntegrationException {

        String requestId = MDC.get("requestId");
        String endpoint = httpRequest.getRequestURI();
        String requestType = Constant.MCA_REQUEST_TYPE;

        log.info("[START] MCA Verification Request | Client: {} | Endpoint: {}", clientId, endpoint);
        log.info("Raw Request: {}", mcaRequest);

        CommonRequest commonRequest = mcaRequestMapper.toCommonRequest(mcaRequest);
        commonRequest.setRequestId(requestId);

        CommonResponse commonResponse = requestProcessingService.processRequest(requestType, commonRequest, clientId, endpoint);

        McaResponse mcaResponse = mcaResponseMapper.toMcaResponse(commonResponse);
        JsonNode dataNode = new ObjectMapper().valueToTree(mcaResponse);
        commonResponse.setData(dataNode);

        log.info("[SUCCESS] MCA Verification Completed");
        return ResponseEntity.ok(commonResponse);
    }

    //        @PostMapping(value = "/{requestType}")
    @PostMapping(value = "/test")
    public ResponseEntity<CommonResponse> processGenericRequest(
            @PathVariable String requestType,
            @Valid @RequestBody CommonRequest request,
            @AuthenticationPrincipal String clientId,
            HttpServletRequest httpRequest // Inject HttpServletRequest to get URI
    ) throws GatewayException, ProviderIntegrationException { // Propagate exceptions

        // Retrieve requestId from AuditContextHolder (set by ApiKeyAuthenticationFilter)
        // This ensures consistency across the request lifecycle.
        String requestId = AuditContextHolder.getContext() != null ? AuditContextHolder.getContext().getRequestId() : "unknown-req-at-controller";

        // Ensure the CommonRequest also has this requestId for consistency downstream
        // This is important if requestId was only generated in the filter and not yet set in CommonRequest
        if (request.getRequestId() == null || request.getRequestId().isEmpty()) {
            request.setRequestId(requestId);
        } else {
            // If CommonRequest already has a requestId, ensure AuditContextHolder is updated (though service will also do this)
            if (AuditContextHolder.getContext() != null) {
                AuditContextHolder.getContext().setRequestId(request.getRequestId());
                requestId = request.getRequestId(); // Use the one from CommonRequest if it exists
            }
        }

        // Get the internal API endpoint from the HttpServletRequest
        String internalApiEndpoint = httpRequest.getRequestURI();

        log.info("Received request for type: {} from client: {} at endpoint: {}",
                requestType, clientId, internalApiEndpoint);

        // Pass the internalApiEndpoint to the service layer
        CommonResponse response = requestProcessingService.processRequest(requestType, request, clientId, internalApiEndpoint);

        log.info("Finished request for type: {} for client: {} at endpoint: {}",
                requestType, clientId, internalApiEndpoint);

        return ResponseEntity.ok(response);
    }
}