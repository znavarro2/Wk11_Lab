/**
 * @author rain
 * @date 12/3/2026
 */
package ca.campusbank.atm.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

public class PinHasher {
    private static final SecureRandom RANDOM = new SecureRandom();

    private PinHasher() {}

    public static String hashPin(String pin) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        String saltHex = HexFormat.of().formatHex(salt);
        String digestHex = sha256Hex(saltHex + ":" + pin);
        return saltHex + ":" + digestHex;
    }

    public static boolean verifyPin(String rawPin, String storedHash) {
        if (rawPin == null || storedHash == null || !storedHash.contains(":")) {
            return false;
        }
        String[] parts = storedHash.split(":", 2);
        String saltHex = parts[0];
        String expectedHex = parts[1];
        String actualHex = sha256Hex(saltHex + ":" + rawPin);
        return MessageDigest.isEqual(
                actualHex.getBytes(StandardCharsets.UTF_8),
                expectedHex.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public static void main(String[] args) {
        System.out.println("PIN 1234 hash: " + hashPin("1234"));
        System.out.println("PIN 5678 hash: " + hashPin("5678"));
    }
}