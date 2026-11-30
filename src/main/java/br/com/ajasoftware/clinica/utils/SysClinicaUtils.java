package br.com.ajasoftware.clinica.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

public class SysClinicaUtils {

    private static final String CODE_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Generates a SHA-256 hash for a given string.
     * @param input Raw text (e.g., clean CPF).
     * @return 64-character hex string.
     */
    public static String generateSha256(String input) {
        if (input == null) return null;

        try {
            // Standardizes input by removing non-digits (for CPF/RG)
            String cleanInput = input.replaceAll("\\D", "");

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedHash = digest.digest(cleanInput.getBytes(StandardCharsets.UTF_8));

            // HexFormat is a clean way available in modern Java (from Java 17+)
            return HexFormat.of().formatHex(encodedHash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Erro ao processar hash de segurança.", e);
        }
    }

    /**
     * Generates a friendly, unambiguous validation code in the format VAL-XXXX-XXXX.
     * Excludes easily confusable characters (0, O, 1, I).
     */
    public static String generateValidationCode() {
        StringBuilder sb = new StringBuilder("VAL-");
        for (int i = 0; i < 8; i++) {
            if (i == 4) {
                sb.append('-');
            }
            sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }
}

