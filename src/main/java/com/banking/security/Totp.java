package com.banking.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.*;

/** Time-based one-time passwords (RFC 6238), as used by authenticator apps. */
public final class Totp {
    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    public static String newSecret() {
        var random = new SecureRandom();
        var s = new StringBuilder();
        for (int i = 0; i < 32; i++) s.append(BASE32.charAt(random.nextInt(32)));
        return s.toString();
    }

    public static boolean matches(String secret, String code) {
        long step = System.currentTimeMillis() / 30_000;
        for (long t = step - 1; t <= step + 1; t++) // allow for small clock differences
            if (code(secret, t).equals(code)) return true;
        return false;
    }

    static String code(String secret, long step) {
        var key = ByteBuffer.allocate(secret.length() * 5 / 8);
        int buffer = 0, bits = 0;
        for (char c : secret.toCharArray()) {
            buffer = (buffer << 5) | BASE32.indexOf(c);
            bits += 5;
            if (bits >= 8) key.put((byte) (buffer >> (bits -= 8)));
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key.array(), "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());
            int offset = hash[hash.length - 1] & 0xf;
            int value = ByteBuffer.wrap(hash, offset, 4).getInt() & 0x7fffffff;
            return String.format("%06d", value % 1_000_000);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
