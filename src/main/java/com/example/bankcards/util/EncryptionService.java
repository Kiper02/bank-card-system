package com.example.bankcards.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class EncryptionService {

    private static final int GCM_IV_SIZE = 12;
    private static final int GCM_TAG_SIZE = 128;

    private final SecretKey key;
    private final SecureRandom secureRandom;

    public EncryptionService(@Value("${encryption.secret:404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970}") String secretKey) {
        byte[] keyBytes = secretKey.getBytes();
        byte[] aesKey = new byte[32];
        System.arraycopy(keyBytes, 0, aesKey, 0, Math.min(keyBytes.length, 32));
        this.key = new SecretKeySpec(aesKey, "AES");
        this.secureRandom = new SecureRandom();
    }


    public String encrypt(String plainText) {
        try {
            byte[] iv = new byte[GCM_IV_SIZE];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_SIZE, iv);
            cipher.init(Cipher.ENCRYPT_MODE, key, parameterSpec);

            byte[] cipherText = cipher.doFinal(plainText.getBytes());

            byte[] encrypted = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, encrypted, 0, iv.length);
            System.arraycopy(cipherText, 0, encrypted, iv.length, cipherText.length);

            return Base64.getEncoder().encodeToString(encrypted);

        } catch (Exception e) {
            throw new RuntimeException("Ошибка при шифровании данных", e);
        }
    }


    public String decrypt(String encryptedData) {
        try {
            byte[] decoded = Base64.getDecoder().decode(encryptedData);

            byte[] iv = new byte[GCM_IV_SIZE];
            byte[] cipherText = new byte[decoded.length - GCM_IV_SIZE];

            System.arraycopy(decoded, 0, iv, 0, GCM_IV_SIZE);
            System.arraycopy(decoded, GCM_IV_SIZE, cipherText, 0, cipherText.length);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_SIZE, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, parameterSpec);

            byte[] plainText = cipher.doFinal(cipherText);

            return new String(plainText);

        } catch (Exception e) {
            throw new RuntimeException("Ошибка при расшифровке данных", e);
        }
    }

    public String maskCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.isEmpty()) {
            return "****";
        }

        String digits = cardNumber.replaceAll("\\D", "");

        if (digits.length() < 4) {
            return "****";
        }

        String last4 = digits.substring(digits.length() - 4);

        return "**** **** **** " + last4;
    }
}