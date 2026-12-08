package com.library.config;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class AppContextListenerTest {

    @Test
    void contextInitializedDoesNotThrowWhenDatabaseIsUnavailable() {
        ServletContext ctx = (ServletContext) Proxy.newProxyInstance(
                ServletContext.class.getClassLoader(),
                new Class[]{ServletContext.class},
                (proxy, method, args) -> null
        );
        AppContextListener listener = new AppContextListener();
        assertDoesNotThrow(() -> listener.contextInitialized(new ServletContextEvent(ctx)));
    }
}
