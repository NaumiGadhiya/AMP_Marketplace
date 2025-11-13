package com.pwc.amp.marketplace.audit;

import org.slf4j.MDC;

public class AuditContextHolder {
    private static final ThreadLocal<AuditContext> contextHolder = new ThreadLocal<>();
    private static final String REQUEST_ID_MDC_KEY = "requestId"; // Define MDC key


    public static void setContext(AuditContext context) {
        contextHolder.set(context);
        if (context != null && context.getRequestId() != null) {
            MDC.put(REQUEST_ID_MDC_KEY, context.getRequestId()); // Put requestId into MDC
        }
    }

    public static AuditContext getContext() {
        return contextHolder.get();
    }

    public static void clearContext() {
        contextHolder.remove();
        MDC.remove(REQUEST_ID_MDC_KEY);// Remove requestId from MDC when context is cleared

    }
}