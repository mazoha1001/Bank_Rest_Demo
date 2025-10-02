package com.example.bank_rest_demo.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EncryptionUtilTest {

    private EncryptionUtil encryptionUtil;

    @BeforeEach
    void setUp() {
        encryptionUtil = new EncryptionUtil();
    }

    @Test
    void testEncryptAndDecrypt() {
        String original = "1234567890123456";
        String encrypted = encryptionUtil.encrypt(original);
        String decrypted = encryptionUtil.decrypt(encrypted);

        assertNotEquals(original, encrypted);
        assertEquals(original, decrypted);
    }

    @Test
    void testMaskCardNumber() {
        String cardNumber = "1234567890123456";
        String encrypted = encryptionUtil.encrypt(cardNumber);
        String masked = encryptionUtil.maskCardNumber(encrypted);

        assertEquals("**** **** **** 3456", masked);
        assertFalse(masked.contains("1234567890"));
    }

    @Test
    void testEncryptionConsistency() {
        String original = "9876543210987654";
        String encrypted1 = encryptionUtil.encrypt(original);
        String encrypted2 = encryptionUtil.encrypt(original);

        assertEquals(encrypted1, encrypted2);
    }
}
