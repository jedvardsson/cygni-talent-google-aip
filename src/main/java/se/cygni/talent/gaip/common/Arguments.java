package se.cygni.talent.gaip.common;

import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Arguments {
    /**
     * User settable resource ID:s <a href="https://google.aip.dev/122">Google AIP-122</a>
     */
    private static final Pattern RFC1034_RESOURCE_ID_PATTERN = Pattern.compile("[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?");


    private Arguments() {
    }

    public static String parseProgramId(String value, String field) {
        return parseRfc1034ResourceId(value, field);
    }

    private static String parseRfc1034ResourceId(String value, String field) {
        return parsePattern(value, field, RFC1034_RESOURCE_ID_PATTERN);
    }

    public static String parsePattern(String value, String field, Pattern pattern) {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException("required field: " + field);
        }
        Matcher matcher = pattern.matcher(value);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("%s must match /%s/: %s".formatted(field, pattern.pattern(), value));
        }
        return matcher.group();
    }

    public static <V, T> T parse(V value, String field, Function<? super V, T> parser) {
        if (value == null || (value instanceof String s && s.isEmpty())) {
            throw new IllegalArgumentException("required field: " + field);
        }
        try {
            return parser.apply(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("invalid field %s: %s".formatted(field, value));
        }
    }

    public static String requireNonEmpty(String s, String field) {
        if (s == null || s.isEmpty()) {
            throw new IllegalArgumentException(field + ": must not be empty");
        }
        return s;
    }
}
