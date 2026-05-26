package se.cygni.talent.gaip.tv;


import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Service;
import se.cygni.talent.gaip.grpc.GrpcUtil;
import se.cygni.talent.gaip.tv.v1.GetPersonRequest;
import se.cygni.talent.gaip.tv.v1.Person;
import se.cygni.talent.gaip.tv.v1.PersonServiceGrpc;

@Service
public class PersonService extends PersonServiceGrpc.PersonServiceImplBase {

    @Override
    public void getPerson(GetPersonRequest request, StreamObserver<Person> responseObserver) {
        GrpcUtil.handleResponse(responseObserver, () -> {
            String personId = request.getPersonId();
            return switch (personId) {
                case "jon" -> Person.newBuilder()
                    .setFirstName("Jon")
                    .setLastName("Edvardsson")
                    .setBirthYear(1973)
                    .build();
                case "bob" -> Person.newBuilder()
                    .setFirstName("Bob")
                    .setLastName("Hope")
                    .build();
                default -> throw new IllegalStateException("Unexpected value: " + personId);
            };
        });
    }


}
