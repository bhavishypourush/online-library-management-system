package com.library.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CorsFilterTest {

    @Test
    void allowedOriginReceivesCredentialedCorsHeaders() throws Exception {
        CorsFilter filter = new CorsFilter("https://library-app.vercel.app, http://localhost:5173");
        Map<String, String> headers = new HashMap<>();
        AtomicInteger status = new AtomicInteger(200);
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        HttpServletRequest req = mockRequest("GET", "https://library-app.vercel.app");
        HttpServletResponse resp = mockResponse(status, headers);
        FilterChain chain = (r, s) -> chainCalled.set(true);

        filter.doFilter(req, resp, chain);

        assertTrue(chainCalled.get());
        assertEquals("https://library-app.vercel.app", headers.get("Access-Control-Allow-Origin"));
        assertEquals("true", headers.get("Access-Control-Allow-Credentials"));
        assertEquals("Origin", headers.get("Vary"));
        assertEquals("GET, POST, PUT, PATCH, DELETE, OPTIONS", headers.get("Access-Control-Allow-Methods"));
        assertEquals("Content-Type, X-CSRF-Token", headers.get("Access-Control-Allow-Headers"));
        assertEquals("X-CSRF-Token", headers.get("Access-Control-Expose-Headers"));
    }

    @Test
    void rejectedOriginDoesNotReceiveAllowOriginOrWildcard() throws Exception {
        CorsFilter filter = new CorsFilter("https://library-app.vercel.app");
        Map<String, String> headers = new HashMap<>();
        AtomicInteger status = new AtomicInteger(200);
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        HttpServletRequest req = mockRequest("GET", "https://evil.example.com");
        HttpServletResponse resp = mockResponse(status, headers);
        FilterChain chain = (r, s) -> chainCalled.set(true);

        filter.doFilter(req, resp, chain);

        assertTrue(chainCalled.get());
        assertNull(headers.get("Access-Control-Allow-Origin"));
    }

    @Test
    void optionsPreflightReturns204WithoutCallingChain() throws Exception {
        CorsFilter filter = new CorsFilter("http://localhost:5173");
        Map<String, String> headers = new HashMap<>();
        AtomicInteger status = new AtomicInteger();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        HttpServletRequest req = mockRequest("OPTIONS", "http://localhost:5173");
        HttpServletResponse resp = mockResponse(status, headers);
        FilterChain chain = (r, s) -> chainCalled.set(true);

        filter.doFilter(req, resp, chain);

        assertFalse(chainCalled.get());
        assertEquals(204, status.get());
        assertEquals("http://localhost:5173", headers.get("Access-Control-Allow-Origin"));
    }

    private HttpServletRequest mockRequest(String methodName, String origin) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getMethod" -> methodName;
                    case "getHeader" -> "Origin".equalsIgnoreCase((String) args[0]) ? origin : null;
                    default -> null;
                }
        );
    }

    private HttpServletResponse mockResponse(AtomicInteger status, Map<String, String> headers) {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "setStatus" -> status.set((Integer) args[0]);
                        case "setHeader" -> headers.put((String) args[0], (String) args[1]);
                        default -> {
                        }
                    }
                    return null;
                }
        );
    }
}
