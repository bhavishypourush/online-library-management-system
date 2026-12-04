package com.library.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthFilterTest {
    private final AuthFilter filter = new AuthFilter();

    @Test
    void unauthenticatedRequestToProtectedRouteReturns401() throws Exception {
        AtomicInteger status = new AtomicInteger();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        HttpServletRequest req = mockRequest("GET", "/api/admin/books", null, null);
        HttpServletResponse resp = mockResponse(status, new StringWriter());
        FilterChain chain = (r, s) -> chainCalled.set(true);

        filter.doFilter(req, resp, chain);

        assertEquals(401, status.get());
        assertFalse(chainCalled.get());
    }

    @Test
    void memberAccessingAdminRouteReturns403() throws Exception {
        AtomicInteger status = new AtomicInteger();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        HttpSession session = mockSession(2L, "MEMBER", "csrf-123");
        HttpServletRequest req = mockRequest("GET", "/api/admin/books", session, null);
        HttpServletResponse resp = mockResponse(status, new StringWriter());
        FilterChain chain = (r, s) -> chainCalled.set(true);

        filter.doFilter(req, resp, chain);

        assertEquals(403, status.get());
        assertFalse(chainCalled.get());
    }

    @Test
    void stateChangingRequestWithoutCsrfTokenReturns403() throws Exception {
        AtomicInteger status = new AtomicInteger();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        HttpSession session = mockSession(1L, "ADMIN", "csrf-secret");
        HttpServletRequest req = mockRequest("POST", "/api/admin/books", session, null);
        HttpServletResponse resp = mockResponse(status, new StringWriter());
        FilterChain chain = (r, s) -> chainCalled.set(true);

        filter.doFilter(req, resp, chain);

        assertEquals(403, status.get());
        assertFalse(chainCalled.get());
    }

    @Test
    void validAdminSessionWithCsrfTokenPassesFilter() throws Exception {
        AtomicInteger status = new AtomicInteger(200);
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        HttpSession session = mockSession(1L, "ADMIN", "csrf-secret");
        HttpServletRequest req = mockRequest("POST", "/api/admin/books", session, "csrf-secret");
        HttpServletResponse resp = mockResponse(status, new StringWriter());
        FilterChain chain = (r, s) -> chainCalled.set(true);

        filter.doFilter(req, resp, chain);

        assertTrue(chainCalled.get());
    }

    private HttpSession mockSession(long userId, String role, String csrfToken) {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("userId", userId);
        attrs.put("role", role);
        attrs.put("csrfToken", csrfToken);

        return (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class[]{HttpSession.class},
                (proxy, method, args) -> {
                    if ("getAttribute".equals(method.getName())) {
                        return attrs.get(args[0]);
                    }
                    return null;
                }
        );
    }

    private HttpServletRequest mockRequest(String methodName, String uri, HttpSession session, String csrfHeader) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getMethod" -> methodName;
                    case "getRequestURI" -> uri;
                    case "getContextPath" -> "";
                    case "getSession" -> session;
                    case "getHeader" -> "X-CSRF-Token".equalsIgnoreCase((String) args[0]) ? csrfHeader : null;
                    default -> null;
                }
        );
    }

    private HttpServletResponse mockResponse(AtomicInteger status, StringWriter body) {
        PrintWriter writer = new PrintWriter(body);
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "setStatus" -> status.set((Integer) args[0]);
                        case "getWriter" -> {
                            return writer;
                        }
                        default -> {
                        }
                    }
                    return null;
                }
        );
    }
}
