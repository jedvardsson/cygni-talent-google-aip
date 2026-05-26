package se.cygni.talent.gaip;

import se.cygni.talent.gaip.grpc.GrpcProperties;
import io.grpc.BindableService;
import io.grpc.protobuf.services.ProtoReflectionServiceV1;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableConfigurationProperties({GrpcProperties.class})
public class Application {
    @Bean
    public BindableService reflectionService() {
        return ProtoReflectionServiceV1.newInstance();
    }

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
