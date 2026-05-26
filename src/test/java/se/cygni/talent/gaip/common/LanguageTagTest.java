package se.cygni.talent.gaip.common;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class LanguageTagTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "und",
        "sv",
        "sv-SE",
        "de",
        "de-CH",
        "de-DE-1901",
        "es-419",
        "sl-IT-nedis",
        "en-US-boont",
        "mn-Cyrl-MN",
        "x-fr-CH",
        "en-GB-boont-r-extended-sequence-x-private",
        "sr-Cyrl",
        "sr-Latn",
        "hy-Latn-IT-arevela",
        "zh-TW",
    })
    void testValid(String tag) {
        Assertions.assertEquals(tag, LanguageTag.parse(tag).toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "e",
        "abcdefghijk",
        "se-abcdefghijk"
    })
    void testInvalid(String tag) {
        Assertions.assertThrows(IllegalArgumentException.class, () -> LanguageTag.parse(tag));
    }
}
