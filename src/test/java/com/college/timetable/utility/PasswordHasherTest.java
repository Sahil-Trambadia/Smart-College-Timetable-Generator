package com.college.timetable.utility;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {
    @Test void hashIsNeverThePlainPasswordAndVerifies() {
        String hash = PasswordHasher.hash("Secret#123");
        assertFalse(hash.contains("Secret#123"));
        assertTrue(hash.startsWith("pbkdf2$"));
        assertTrue(PasswordHasher.verify("Secret#123", hash));
        assertFalse(PasswordHasher.verify("secret#123", hash));
        assertFalse(PasswordHasher.verify("", hash));
        assertFalse(PasswordHasher.verify("x", "not-a-hash"));
    }

    @Test void sameLetterPasswordGetsDifferentSalts() {
        assertNotEquals(PasswordHasher.hash("abc123"), PasswordHasher.hash("abc123"));
    }
}
