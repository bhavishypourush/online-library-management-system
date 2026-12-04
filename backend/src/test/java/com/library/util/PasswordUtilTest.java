package com.library.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void hashAndVerifySuccess() {
        String raw = "StrongPass#2026";
        String hashed = PasswordUtil.hash(raw);

        assertNotEquals(raw, hashed);
        assertTrue(hashed.startsWith("$2a$") || hashed.startsWith("$2b$"));
        assertTrue(PasswordUtil.verify(raw, hashed));
    }

    @Test
    void verifyFailsForWrongPassword() {
        String hashed = PasswordUtil.hash("CorrectPass123");
        assertFalse(PasswordUtil.verify("WrongPass123", hashed));
    }

    @Test
    void hashRejectsBlankPassword() {
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hash("   "));
    }
}
