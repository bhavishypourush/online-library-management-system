package com.library.config;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseConfigTest {

    @Test
    void connectsToSupabaseWhenEnvVarsProvided() {
        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");

        Assumptions.assumeTrue(
                url != null && !url.isBlank()
                        && user != null && !user.isBlank()
                        && password != null && !password.isBlank(),
                "Skipping live DB connectivity test because DB_URL/DB_USER/DB_PASSWORD are not set"
        );

        DatabaseConfig.init();
        try {
            assertTrue(DatabaseConfig.verifyConnectivity(), "Expected SELECT 1 to succeed against Supabase");
        } finally {
            DatabaseConfig.shutdown();
        }
    }
}
