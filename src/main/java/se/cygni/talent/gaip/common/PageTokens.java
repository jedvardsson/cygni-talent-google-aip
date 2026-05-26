package se.cygni.talent.gaip.common;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.smile.SmileMapper;

import java.util.Base64;
import java.util.Optional;

public class PageTokens {

    private static final ObjectMapper MAPPER = SmileMapper.builder()
            .build();

    public static <T> Optional<T> parseOptional(String s, Class<T> type) {
        try {
            if (s == null || s.isEmpty()) {
                return Optional.empty();
            }
            byte[] bytes = Base64.getUrlDecoder().decode(s);
            return Optional.of(MAPPER.readValue(bytes, type));
        } catch (JacksonException e) {
            throw new IllegalArgumentException("Invalid page token: " + s, e);
        }
    }

    public static String format(Object token) {
        try {
            byte[] bytes = MAPPER.writeValueAsBytes(token);
            return Base64.getUrlEncoder().encodeToString(bytes);
        } catch (JacksonException e) {
            throw new IllegalArgumentException(e);
        }
    }
}
