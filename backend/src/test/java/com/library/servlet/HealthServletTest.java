package com.library.servlet;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class HealthServletTest {

    @Test
    void healthServletCanBeInstantiated() {
        HealthServlet servlet = new HealthServlet();
        assertNotNull(servlet);
    }
}
