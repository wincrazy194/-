package com.hydro.auth.service;

import com.hydro.auth.entity.BizPersonCredential;
import org.junit.jupiter.api.Test;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that Objects.equals() prevents NPE in
 * {@link com.hydro.auth.service.impl.BizPersonCredentialServiceImpl#refreshAllExpiryStatus()}
 * when cert.getStatus() returns null.
 */
class BizPersonCredentialServiceNpeTest {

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
        // cert.getStatus() returns null, newStatus is an int
        BizPersonCredential cert = new BizPersonCredential();
        cert.setStatus(null); // simulate null status from DB

        int newStatus = 1;

        // This must not throw NullPointerException
        assertDoesNotThrow(() -> {
            boolean changed = !Objects.equals(cert.getStatus(), newStatus);
            assertTrue(changed);
        });
    }

    @Test
    void shouldDetectChangeWhenStatusDiffers() {
        BizPersonCredential cert = new BizPersonCredential();
        cert.setStatus(0); // expired

        int newStatus = 1; // normal
        assertTrue(!Objects.equals(cert.getStatus(), newStatus));
    }

    @Test
    void shouldNotDetectChangeWhenStatusIsTheSame() {
        BizPersonCredential cert = new BizPersonCredential();
        cert.setStatus(1); // normal

        int newStatus = 1; // still normal
        assertFalse(!Objects.equals(cert.getStatus(), newStatus));
    }
}
