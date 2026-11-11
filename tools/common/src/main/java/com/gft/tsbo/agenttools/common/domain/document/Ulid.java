package com.gft.tsbo.agenttools.common.domain.document;

import java.util.random.RandomGenerator;

/** ULIDs: 48 bits of milliseconds and 80 random bits, as 26 characters of Crockford base32. */
public final class Ulid {

    public static final int LENGTH = 26;
    private static final char[] ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();

    private Ulid() {
    }

    public static String next(long epochMillis, RandomGenerator random) {
        if (epochMillis < 0 || epochMillis >= (1L << 48)) {
            throw new IllegalArgumentException("time out of ULID range: " + epochMillis);
        }
        var chars = new char[LENGTH];
        long time = epochMillis;
        for (int i = 9; i >= 0; i--) {
            chars[i] = ALPHABET[(int) (time & 31)];
            time >>>= 5;
        }
        for (int i = 10; i < LENGTH; i++) {
            chars[i] = ALPHABET[random.nextInt(32)];
        }
        return new String(chars);
    }

    public static boolean isValid(String text) {
        if (text.length() != LENGTH || text.charAt(0) > '7') {
            return false;
        }
        for (char c : text.toCharArray()) {
            if (new String(ALPHABET).indexOf(c) < 0) {
                return false;
            }
        }
        return true;
    }
}
