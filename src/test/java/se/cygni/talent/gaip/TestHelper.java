package se.cygni.talent.gaip;

import java.util.concurrent.ThreadLocalRandom;

public class TestHelper {

    public static String randomStringId(String prefix) {
        return prefix + "%08x".formatted(ThreadLocalRandom.current().nextInt());
    }
}
