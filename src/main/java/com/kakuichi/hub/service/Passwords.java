package com.kakuichi.hub.service;

import java.security.*;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Java標準のPBKDF2-HMAC-SHA256で管理者パスワードをハッシュ化する。 */
public final class Passwords {
    private static final int ITERATIONS = 600000;
    private Passwords() {}
    public static String hash(String password) {
        if (password == null || password.length() < 12 || password.length() > 128)
            throw new IllegalArgumentException("パスワードは12〜128文字で設定してください。");
        byte[] salt = new byte[16]; new SecureRandom().nextBytes(salt);
        return "pbkdf2$" + ITERATIONS + "$" + Base64.getEncoder().encodeToString(salt) + "$" + Base64.getEncoder().encodeToString(derive(password, salt, ITERATIONS));
    }
    public static boolean verify(String password, String encoded) {
        try {
            String[] p = encoded.split("\\$");
            if (p.length != 4 || !p[0].equals("pbkdf2") || password == null || password.length() > 128) return false;
            int n = Integer.parseInt(p[1]); if (n < 100000 || n > 2000000) return false;
            return MessageDigest.isEqual(Base64.getDecoder().decode(p[3]), derive(password, Base64.getDecoder().decode(p[2]), n));
        } catch (RuntimeException e) { return false; }
    }
    private static byte[] derive(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        catch (GeneralSecurityException e) { throw new IllegalStateException("認証機能を利用できません。", e); }
        finally { spec.clearPassword(); }
    }
}
