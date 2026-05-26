package se.cygni.talent.gaip.db;

import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.Jdbi;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationInitializer;
import org.springframework.stereotype.Service;

import java.util.function.Function;

@Service
public class DbClient {

    private final Jdbi jdbi;

    public DbClient(Jdbi jdbi, ObjectProvider<@NotNull FlywayMigrationInitializer> flywayInitializer) {
        // conditional depends-on flyway if enabled
        FlywayMigrationInitializer ignore = flywayInitializer.getIfAvailable();
        this.jdbi = jdbi;
    }

    public <R> R withHandle(Function<Handle, ? extends R> action) {
        return jdbi.withHandle(action::apply);
    }
}
