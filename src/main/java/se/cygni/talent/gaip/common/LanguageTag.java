package se.cygni.talent.gaip.common;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.IllformedLocaleException;
import java.util.Locale;
import java.util.Objects;

public final class LanguageTag {
    private final String value;

    private LanguageTag(String value) {
        this.value = validate(value);
    }

    @JsonCreator
    public static LanguageTag parse(String s) {
        return new LanguageTag(s);
    }

    public static String validate(String s) {
        try {
            Locale.Builder b = new Locale.Builder();
            b.setLanguageTag(s);
            return s;
        } catch (IllformedLocaleException e) {
            throw new IllegalArgumentException("Not a well formed language tag: " + s);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LanguageTag that = (LanguageTag) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @JsonValue
    @Override
    public String toString() {
        return value;
    }
}
