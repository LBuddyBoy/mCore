package dev.minechase.core.api.util;

import org.apache.commons.codec.binary.Base64;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class HashUtil {

    private final Cipher ecipher;
    private final Cipher dcipher;
    private static final String key = "bcD@g@s3%92B&#Zq";

    public HashUtil(SecretKey key) throws Exception {
        ecipher = Cipher.getInstance("AES");
        dcipher = Cipher.getInstance("AES");
        ecipher.init(Cipher.ENCRYPT_MODE, key);
        dcipher.init(Cipher.DECRYPT_MODE, key);
    }

    public String encrypt(String str) throws Exception {
        byte[] utf8 = str.getBytes(StandardCharsets.UTF_8);
        byte[] enc = ecipher.doFinal(utf8);

        return Base64.encodeBase64String(enc);
    }

    public String decrypt(String str) throws Exception {
        byte[] dec = Base64.decodeBase64(str);
        byte[] utf8 = dcipher.doFinal(dec);

        return new String(utf8, StandardCharsets.UTF_8);
    }

    public static String encryptUsingKey(String str) {
        if (str == null) return "";
        SecretKey secretKey = new SecretKeySpec(key.getBytes(), "AES");
        HashUtil encrypter;

        try {
            encrypter = new HashUtil(secretKey);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
        String encrypted;
        try {
            encrypted = encrypter.encrypt(str);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }

        return encrypted;
    }

    public static String decryptUsingKey(String str) {
        SecretKey secretKey = new SecretKeySpec(key.getBytes(), "AES");
        HashUtil encrypter;
        try {
            encrypter = new HashUtil(secretKey);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }

        try {
            return encrypter.decrypt(str);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

}