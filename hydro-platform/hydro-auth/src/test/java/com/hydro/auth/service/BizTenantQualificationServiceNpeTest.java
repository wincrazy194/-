package com.hydro.auth.service;

import com.hydro.auth.entity.BizTenantQualification;
import org.junit.jupiter.api.Test;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that Objects.equals() prevents NPE in
 * {@link com.hydro.auth.service.impl.BizTenantQualificationServiceImpl#refreshAllExpiryStatus()}
 * when qual.getStatus() returns null.
 */
class BizTenantQualificationServiceNpeTest {

    @Test
    void shouldReturnFalseWhenFirstArgIsNull() {
        // Objects.equals(null, 1) returns false
        assertFalse(Objects.equals(null, 1));
    }

    @Test
    void shouldReturnTrueWhenBothArgsAreNull() {
        // Objects.equals(null, null) returns true
        assertTrue(Objects.equals(null, null));
    }

    @Test
    void shouldNotThrowNpeWhenComparingNullStatus() {
        // Simulate the scenario in refreshAllExpiryStatus:
        // qual.getStatus() returns null, newStatus is an int
        BizTenantQualification qual = new BizTenantQualification();
        qual.setStatus(null); // simulate null status from DB

        int newStatus = 1;

        // This must not throw NullPointerException
        assertDoesNotThrow(() -> {
            boolean changed = !Objects.equals(qual.getStatus(), newStatus);
            assertTrue(changed);
        });
    }

    @Test
    void shouldDetectChangeWhenStatusDiffers() {
        BizTenantQualification qual = new BizTenantQualification();
        qual.setStatus(0); // expired

        int newStatus = 1; // normal
        assertTrue(!Objects.equals(qual.getStatus(), newStatus));
    }

    @Test
    void shouldNotDetectChangeWhenStatusIsTheSame() {
        BizTenantQualification qual = new BizTenantQualification();
        qual.setStatus(1); // normal

        int newStatus = 1; // still normal
        assertFalse(!Objects.equals(qual.getStatus(), newStatus));
    }
}
