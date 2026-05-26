package se.cygni.talent.gaip.tv;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import se.cygni.talent.gaip.ApplicationTestConfig;
import se.cygni.talent.gaip.tv.v1.Person;

@SpringBootTest(classes = ApplicationTestConfig.class)
@ActiveProfiles({"test"})
class PersonServiceTest {

    private final PersonClient client;


    @Autowired
    public PersonServiceTest(PersonClient client) {
        this.client = client;
    }


    @Test
    void testGetPerson() {
        Person jon = client.getPerson("jon");
        System.out.println(jon);
    }

}
