package se.cygni.talent.gaip.tv;

import com.google.protobuf.ProtocolStringList;
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Timestamps;
import org.junit.jupiter.api.Test;
import se.cygni.talent.gaip.tv.v1.Person;

import java.text.ParseException;
import java.util.List;

public class PersonTest {

    @Test
    void test() throws ParseException {
        Timestamp ts = Timestamps.parse("2026-05-15T12:00:03.2323Z");
        Person jon = Person.newBuilder()
            .setFirstName("Jon")
            .setLastName("Edvardsson")
            .setBirthYear(1973)
            .setCreateTime(ts)
            .addAllFavoriteFoods(List.of("Spagetti med köttfärssås", "Nasi-goreng"))
            .build();

        List<String> favoriteFoods = jon.getFavoriteFoodsList();

    }

}
