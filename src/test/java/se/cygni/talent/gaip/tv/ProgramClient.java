package se.cygni.talent.gaip.tv;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import se.cygni.talent.gaip.grpc.GrpcChannelWrapper;
import se.cygni.talent.gaip.tv.v1.CreateProgramRequest;
import se.cygni.talent.gaip.tv.v1.DeleteProgramRequest;
import se.cygni.talent.gaip.tv.v1.GetProgramRequest;
import se.cygni.talent.gaip.tv.v1.ListProgramsRequest;
import se.cygni.talent.gaip.tv.v1.ListProgramsResponse;
import se.cygni.talent.gaip.tv.v1.Program;
import se.cygni.talent.gaip.tv.v1.ProgramServiceGrpc;
import se.cygni.talent.gaip.tv.v1.UpdateProgramRequest;

import java.util.List;
import java.util.stream.Stream;

@Service
public class ProgramClient {

    private final ProgramServiceGrpc.ProgramServiceBlockingStub programStub;

    @Autowired
    public ProgramClient(GrpcChannelWrapper wrapper) {
        programStub = ProgramServiceGrpc.newBlockingStub(wrapper.getChannel());
    }

    public Program createProgram(String programId, Program program) {
        return programStub.createProgram(CreateProgramRequest.newBuilder()
            .setProgramId(programId)
            .setProgram(program)
            .build());
    }

    public Program createProgram(CreateProgramRequest request) {
        return programStub.createProgram(request);
    }

    public Program updateProgram(UpdateProgramRequest request) {
        return programStub.updateProgram(request);
    }

    public Program updateProgram(Program program) {
        return updateProgram(UpdateProgramRequest.newBuilder().setProgram(program).build());
    }

    public void deleteProgram(DeleteProgramRequest request) {
        //noinspection ResultOfMethodCallIgnored
        programStub.deleteProgram(request);
    }

    public void deleteProgram(String name) {
        deleteProgram(DeleteProgramRequest.newBuilder().setName(name).build());
    }

    public void deleteProgram(String name, String etag) {
        deleteProgram(DeleteProgramRequest.newBuilder().setName(name).setEtag(etag).build());
    }

    public Program getProgram(GetProgramRequest request) {
        return programStub.getProgram(request);
    }

    public Program getProgram(String name) {
        return getProgram(GetProgramRequest.newBuilder().setName(name).build());
    }

    public ListProgramsResponse listPrograms(ListProgramsRequest request) {
        return programStub.listPrograms(request);
    }

    public Stream<ListProgramsResponse> streamPrograms(ListProgramsRequest request) {
        return Stream.iterate(
            listPrograms(request),
            l -> !ListProgramsResponse.getDefaultInstance().equals(l),
            l -> l.getNextPageToken().isEmpty() ? ListProgramsResponse.getDefaultInstance() : listPrograms(request.toBuilder().setPageToken(l.getNextPageToken()).build()));
    }

    public Stream<List<Program>> streamPrograms(int pageSize) {
        ListProgramsRequest request = ListProgramsRequest.newBuilder().setPageSize(pageSize).build();
        return streamPrograms(request).map(ListProgramsResponse::getProgramsList);
    }
}
