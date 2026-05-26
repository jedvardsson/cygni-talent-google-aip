package se.cygni.talent.gaip.tv;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import se.cygni.talent.gaip.grpc.GrpcChannelWrapper;
import se.cygni.talent.gaip.tv.v1.GetPersonRequest;
import se.cygni.talent.gaip.tv.v1.Person;
import se.cygni.talent.gaip.tv.v1.PersonServiceGrpc;

@Service
public class PersonClient {

    private final PersonServiceGrpc.PersonServiceBlockingStub personStub;

    @Autowired
    public PersonClient(GrpcChannelWrapper wrapper) {
        personStub = PersonServiceGrpc.newBlockingStub(wrapper.getChannel());
    }

    public Person getPerson(GetPersonRequest request) {
        return personStub.getPerson(request);
    }

    public Person getPerson(String personId) {
        GetPersonRequest request = GetPersonRequest.newBuilder()
            .setPersonId(personId)
            .build();
        return getPerson(request);
    }
}
