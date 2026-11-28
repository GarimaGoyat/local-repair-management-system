package com.localrepair.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void hashesAndVerifiesPasswordsWithoutStoringPlaintext() {
        String firstHash = PasswordUtil.hash("SecurePassword123");
        String secondHash = PasswordUtil.hash("SecurePassword123");

        assertNotEquals("SecurePassword123", firstHash);
        assertNotEquals(firstHash, secondHash);
        assertTrue(PasswordUtil.verify("SecurePassword123", firstHash));
        assertFalse(PasswordUtil.verify("incorrect", firstHash));
        assertFalse(PasswordUtil.verify("SecurePassword123", "not-a-password-hash"));
    }

    @Test
    void verifiesTheSqlSeedAdminHash() {
        assertTrue(PasswordUtil.verify("Admin@123",
                "65536:ABEiM0RVZneImaq7zN3u/w==:+i/JERJAnnWwPa09aFO5oYFUzo8bQwIUmd1YE19uEDU="));
        assertTrue(PasswordUtil.verify("Customer@123",
                "65536:ECEyQ1RldoeYqbrL3O3+Dw==:M9r8pm2fyQ6puGquetVr3IG/SzpeCZL5t59notuxLho="));
        assertTrue(PasswordUtil.verify("Provider@123",
                "65536:IDFCU2R1hpeoucrb7P0OHw==:9hQI9sYupJSNgr5MC2icwcPfwFbB5zEkX2ovYjvN9o0="));
    }
}
