package se.cygni.talent.gaip.tv;

import com.google.protobuf.util.Timestamps;
import io.grpc.Status;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import se.cygni.talent.gaip.ApplicationTestConfig;
import se.cygni.talent.gaip.TestHelper;
import se.cygni.talent.gaip.common.VersionEtag;
import se.cygni.talent.gaip.grpc.GrpcAssertions;
import se.cygni.talent.gaip.tv.v1.CreateProgramRequest;
import se.cygni.talent.gaip.tv.v1.Program;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static java.util.Comparator.comparing;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SuppressWarnings("ThrowableNotThrown")
@SpringBootTest(classes = ApplicationTestConfig.class)
@ActiveProfiles({"test"})
class ProgramServiceTest {

    private final ProgramClient client;


    @Autowired
    public ProgramServiceTest(ProgramClient client) {
        this.client = client;
    }

    private CreateProgramRequest newCreateProgramRequest() {
        String programId = TestHelper.randomStringId("p");
        return CreateProgramRequest.newBuilder()
            .setProgram(Program.newBuilder()
                .setDisplayName("display_name1")
                .build())
            .setProgramId(programId)
            .build();
    }

    private Program newProgramForUpdate(Program entity) {
        return entity.toBuilder()
            .clearDisplayName()
            .build();
    }

    @Test
    public void testSaveBase() {
        Program v0 = Program.newBuilder()
            .setDisplayName("some display name")
            .build();

        // test create
        Program v1 = client.createProgram(TestHelper.randomStringId("p"), v0);
        assertEquals(v0, v1.toBuilder().clearName().clearEtag().clearCreateTime().clearUpdateTime().build());

        // test update
        Program v2 = v1.toBuilder()
            .clearDisplayName()
            .build();

        Program v3 = client.updateProgram(v2);
        assertEquals(v0, v1.toBuilder().clearName().clearEtag().clearCreateTime().clearUpdateTime().build());
        assertEquals(v3, client.getProgram(v1.getName()));

        // test delete
        client.deleteProgram(v1.getName());
        GrpcAssertions.assertThrows(Status.Code.NOT_FOUND, () -> client.getProgram(v1.getName()));
    }


    @Test
    void testGet() {
        Program e1 = client.createProgram(newCreateProgramRequest());
        assertEquals(e1, client.getProgram(e1.getName()));
    }

    @Test
    void testCreate() {
        CreateProgramRequest e0 = newCreateProgramRequest();
        Program e1 = client.createProgram(e0);

        assertNotNull(e1.getCreateTime());
        assertEquals(e1.getCreateTime(), e1.getUpdateTime());

        // Sanity check if other fields have been saved
        Program expected = e0.getProgram().toBuilder()
            .setName(e1.getName())
            .setCreateTime(e1.getCreateTime())
            .setUpdateTime(e1.getUpdateTime())
            .setEtag(VersionEtag.of(1).toString())
            .build();
        assertEquals(expected, e1);
    }

    @Test
    void testUpdate() {
        Program e1 = client.createProgram(newCreateProgramRequest());
        Program e2 = newProgramForUpdate(e1);
        Program e3 = client.updateProgram(e2);

        Assertions.assertTrue(Timestamps.compare(e1.getCreateTime(), e3.getUpdateTime()) < 0);

        // Sanity check to ensure that other fields are saved
        Program expected = e2.toBuilder()
            .setUpdateTime(e3.getUpdateTime())
            .setEtag(VersionEtag.parse(e1.getEtag()).increment().toString())
            .build();
        assertEquals(expected, e3);
    }

    @Test
    void testUpdate_NoEtag() {
        Program e1 = client.createProgram(newCreateProgramRequest());
        Program e2 = client.updateProgram(e1.toBuilder().clearEtag().build());
        Assertions.assertEquals(VersionEtag.parse(e1.getEtag()).increment(), VersionEtag.parse(e2.getEtag()));
    }

    @Test
    void testUpdate_NotFound() {
        Program e1 = client.createProgram(newCreateProgramRequest());
        client.deleteProgram(e1.getName(), e1.getEtag());
        GrpcAssertions.assertThrows(Status.Code.NOT_FOUND, () -> client.updateProgram(e1.toBuilder().clearEtag().build()));
    }

    @Test
    void testUpdate_ConcurrentModification() {
        Program e1 = client.createProgram(newCreateProgramRequest());
        GrpcAssertions.assertThrows(Status.Code.ABORTED, () -> client.updateProgram(e1.toBuilder().setEtag(VersionEtag.of(99).toString()).build()));
    }


    @Test
    void testDelete() {
        Program e1 = client.createProgram(newCreateProgramRequest());
        client.deleteProgram(e1.getName(), e1.getEtag());
        GrpcAssertions.assertThrows(Status.Code.NOT_FOUND, () -> client.getProgram(e1.getName()));
    }

    @Test
    void testDelete_NoEtag() {
        Program e1 = client.createProgram(newCreateProgramRequest());
        client.deleteProgram(e1.getName());
        GrpcAssertions.assertThrows(Status.Code.NOT_FOUND, () -> client.getProgram(e1.getName()));
    }

    @Test
    void testDelete_NotFound() {
        Program e1 = client.createProgram(newCreateProgramRequest());
        client.deleteProgram(e1.getName(), e1.getEtag());
        GrpcAssertions.assertThrows(Status.Code.NOT_FOUND, () -> client.deleteProgram(e1.getName()));
    }

    @Test
    void testDelete_ConcurrentModification() {
        Program e1 = client.createProgram(newCreateProgramRequest());
        GrpcAssertions.assertThrows(Status.Code.ABORTED, () -> client.deleteProgram(e1.getName(), VersionEtag.of(0).toString()));
    }

    @Test
    void testList_Ok() {
        List<Program> expected = IntStream.range(0, 9).mapToObj(_ -> client.createProgram(newCreateProgramRequest()))
            .sorted(comparing(Program::getName))
            .toList();
        Set<String> names = expected.stream().map(Program::getName).collect(Collectors.toSet());

        List<Program> actual = client.streamPrograms(5)
            .flatMap(List::stream)
            .filter(e -> names.contains(e.getName()))
            .sorted(comparing(Program::getName))
            .toList();

        assertEquals(expected, actual);
    }
}
