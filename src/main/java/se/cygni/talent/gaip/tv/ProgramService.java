package se.cygni.talent.gaip.tv;

import com.google.protobuf.Empty;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Service;
import se.cygni.talent.gaip.grpc.GrpcUtil;
import se.cygni.talent.gaip.tv.v1.CreateProgramRequest;
import se.cygni.talent.gaip.tv.v1.DeleteProgramRequest;
import se.cygni.talent.gaip.tv.v1.GetProgramRequest;
import se.cygni.talent.gaip.tv.v1.ListProgramsRequest;
import se.cygni.talent.gaip.tv.v1.ListProgramsResponse;
import se.cygni.talent.gaip.tv.v1.Program;
import se.cygni.talent.gaip.tv.v1.ProgramServiceGrpc;
import se.cygni.talent.gaip.tv.v1.UpdateProgramRequest;


@Service
public class ProgramService extends ProgramServiceGrpc.ProgramServiceImplBase {

    private final ProgramDao programDao;

    public ProgramService(ProgramDao programDao) {
        this.programDao = programDao;
    }

    @Override
    public void createProgram(CreateProgramRequest request, StreamObserver<Program> responseObserver) {
        GrpcUtil.handleResponse(responseObserver, () -> programDao.createProgram(request));
    }

    @Override
    public void updateProgram(UpdateProgramRequest request, StreamObserver<Program> responseObserver) {
        GrpcUtil.handleResponse(responseObserver, () -> programDao.updateProgram(request));
    }

    @Override
    public void deleteProgram(DeleteProgramRequest request, StreamObserver<Empty> responseObserver) {
        GrpcUtil.handleResponse(responseObserver, () -> {
            programDao.deleteProgram(request);
            return Empty.getDefaultInstance();
        });
    }

    @Override
    public void getProgram(GetProgramRequest request, StreamObserver<Program> responseObserver) {
        GrpcUtil.handleResponse(responseObserver, () -> programDao.getProgram(request));
    }

    @Override
    public void listPrograms(ListProgramsRequest request, StreamObserver<ListProgramsResponse> responseObserver) {
        GrpcUtil.handleResponse(responseObserver, () -> programDao.listPrograms(request));
    }

}
