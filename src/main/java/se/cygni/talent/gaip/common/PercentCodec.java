package se.cygni.talent.gaip.common;

import javax.annotation.Nullable;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.util.BitSet;

/**
 * Adapted from {@link io.grpc.Uri}
 */
class PercentCodec {

    static final BitSet SEGMENT;

    static {
        // ABNF for URI https://www.rfc-editor.org/rfc/rfc3986#appendix-A
        BitSet genDelims = new BitSet(256);
        genDelims.set(':');
        genDelims.set('/');
        genDelims.set('?');
        genDelims.set('#');
        genDelims.set('[');
        genDelims.set(']');
        genDelims.set('@');

        BitSet subDelims = new BitSet(256);
        subDelims.set('!');
        subDelims.set('$');
        subDelims.set('&');
        subDelims.set('\'');
        subDelims.set('(');
        subDelims.set(')');
        subDelims.set('*');
        subDelims.set('+');
        subDelims.set(',');
        subDelims.set(';');
        subDelims.set('=');

        BitSet alpha = new BitSet(256);
        for (int i = 'a'; i <= 'z'; i++) {
            alpha.set(i);
        }
        for (int i = 'A'; i <= 'Z'; i++) {
            alpha.set(i);
        }

        BitSet digit = new BitSet(256);
        for (int i = '0'; i <= '9'; i++) {
            digit.set(i);
        }

        BitSet unreserved = new BitSet(256);
        unreserved.or(alpha);
        unreserved.or(digit);
        unreserved.set('-');
        unreserved.set('.');
        unreserved.set('_');
        unreserved.set('~');

        BitSet pchar = new BitSet(256);
        pchar.or(unreserved);
        pchar.or(subDelims);
        pchar.set(':');
        pchar.set('@');
        SEGMENT = pchar;
    }

    @Nullable
    static String decode(@Nullable String s, Charset charset) {
        if (s == null || s.indexOf('%') == -1) {
            return s;
        }

        ByteBuffer outBuf = ByteBuffer.allocate(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '%') {
                if (i + 2 >= s.length()) {
                    throw new IllegalArgumentException(
                        "Invalid percent-encoding at index " + i + ": " + s);
                }
                int h1 = Character.digit(s.charAt(i + 1), 16);
                int h2 = Character.digit(s.charAt(i + 2), 16);
                if (h1 == -1 || h2 == -1) {
                    throw new IllegalArgumentException(
                        "Invalid hex digit at index " + i + ": " + s);
                }
                outBuf.put((byte) (h1 << 4 | h2));
                i += 2;
            } else {
                outBuf.put((byte) c);
            }
        }
        outBuf.flip();
        return charset.decode(outBuf).toString();
    }

    @Nullable
    static String encode(@Nullable String s, Charset charset, BitSet allowedChars) {
        if (s == null) {
            return null;
        }
        ByteBuffer bytes = charset.encode(CharBuffer.wrap(s));

        StringBuilder sb = new StringBuilder();
        while (bytes.hasRemaining()) {
            int b = 0xff & bytes.get();
            if (allowedChars.get(b)) {
                sb.append((char) b);
            } else {
                sb.append('%');
                sb.append(hexDigitsByVal[(b & 0xF0) >> 4]);
                sb.append(hexDigitsByVal[b & 0x0F]);
            }
        }
        return sb.toString();
    }
    private static final char[] hexDigitsByVal = "0123456789ABCDEF".toCharArray();

}
