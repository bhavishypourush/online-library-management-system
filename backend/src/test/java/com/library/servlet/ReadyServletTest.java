package com.library.servlet;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReadyServletTest {

    @Test
    void readyReturns503WhenDatabasePoolIsNotInitialized() throws Exception {
        ReadyServlet servlet = new ReadyServlet();
        AtomicInteger status = new AtomicInteger();
        StringWriter body = new StringWriter();
        PrintWriter writer = new PrintWriter(body);

        HttpServletRequest req = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class[]{HttpServletRequest.class},
                (p, m, a) -> null
        );
        HttpServletResponse resp = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class[]{HttpServletResponse.class},
                (p, m, a) -> {
                    if ("setStatus".equals(m.getName())) status.set((Integer) a[0]);
                    if ("getWriter".equals(m.getName())) return writer;
                    return null;
                }
        );

        servlet.doGet(req, resp);
        writer.flush();

        assertEquals(503, status.get());
        assertTrue(body.toString().contains("\"database\":\"down\""));
    }
}
