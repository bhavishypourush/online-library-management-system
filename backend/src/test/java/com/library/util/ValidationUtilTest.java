package com.library.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationUtilTest {

    @Test
    void requireValidEmailNormalizesAndAcceptsValidEmail() {
        assertEquals("student@university.edu", ValidationUtil.requireValidEmail("  Student@University.EDU "));
    }

    @Test
    void requireValidEmailRejectsMalformedEmail() {
        AppException ex = assertThrows(AppException.class, () -> ValidationUtil.requireValidEmail("not-an-email"));
        assertEquals(400, ex.getStatusCode());
    }

    @Test
    void requireNonBlankRejectsEmptyInput() {
        AppException ex = assertThrows(AppException.class, () -> ValidationUtil.requireNonBlank("   ", "Title"));
        assertEquals(400, ex.getStatusCode());
    }
}
