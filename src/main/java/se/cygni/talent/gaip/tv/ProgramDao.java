package se.cygni.talent.gaip.tv;

import com.google.protobuf.Timestamp;
import org.jdbi.v3.core.statement.PreparedBatch;
import org.jdbi.v3.core.statement.Query;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import se.cygni.talent.gaip.common.Arguments;
import se.cygni.talent.gaip.common.LanguageTag;
import se.cygni.talent.gaip.common.PageTokens;
import se.cygni.talent.gaip.common.VersionEtag;
import se.cygni.talent.gaip.db.DbClient;
import se.cygni.talent.gaip.grpc.GrpcException;
import se.cygni.talent.gaip.tv.v1.CreateProgramRequest;
import se.cygni.talent.gaip.tv.v1.DeleteProgramRequest;
import se.cygni.talent.gaip.tv.v1.GetProgramRequest;
import se.cygni.talent.gaip.tv.v1.ListProgramsRequest;
import se.cygni.talent.gaip.tv.v1.ListProgramsResponse;
import se.cygni.talent.gaip.tv.v1.Program;
import se.cygni.talent.gaip.tv.v1.UpdateProgramRequest;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableList;

@Service
public class ProgramDao {

    private static final int MAX_PAGE_SIZE = 1000;
    private static final int DEFAULT_PAGE_SIZE = 100;

    private final DbClient dbClient;

    public ProgramDao(DbClient dbClient) {
        this.dbClient = dbClient;
    }

    @Transactional
    public Program createProgram(CreateProgramRequest request) {
        String programId = Arguments.requireNonEmpty(request.getProgramId(), "program_id");
        String name = new ProgramName(programId).toString();
        if (!request.hasProgram()) {
            throw GrpcException.requiredArgument("program");
        }
        Program program = request.getProgram()
            .toBuilder()
            .setName(name)
            .build();
        return saveProgram(program, SaveMode.CREATE);
    }

    @Transactional
    public Program updateProgram(UpdateProgramRequest request) {
        if (!request.hasProgram()) {
            throw GrpcException.requiredArgument("program");
        }
        return saveProgram(request.getProgram(), SaveMode.UPDATE);
    }

    private Program saveProgram(Program program, SaveMode mode) {
        return dbClient.withHandle(h -> {
            ProgramName name = Arguments.parse(program.getName(), "name", ProgramName::parse);
            Long version = VersionEtag.tryParseVersion(program.getEtag());

            Query query;
            query = switch (mode) {
                case CREATE -> h.createQuery("""
                    insert into program (program_id, program_name, version, create_time, update_time, display_name)
                    values (:program_id, :program_name, 1, statement_timestamp(), statement_timestamp(), :display_name)
                    on conflict (program_id) do nothing
                    returning program_id, version, create_time, update_time
                    """);
                case UPDATE -> h.createQuery("""
                    update program t set
                        version = version + 1,
                        update_time = statement_timestamp(),
                        display_name = :display_name
                    where t.program_id = :program_id and (:version is null or t.version = :version)
                    returning program_id, version, create_time, update_time
                    """);
            };

            String displayName = !program.hasDisplayName() && program.getDisplayName().isEmpty() ? null : program.getDisplayName();
            return query
                .bind("program_id", name.programId())
                .bind("program_name", name.toString())
                .bind("version", version)
                .bind("display_name", displayName)
                .map(r ->
                    program.toBuilder().setName(name.toString())
                        .setEtag(VersionEtag.format(r.getColumn("version", Long.class)))
                        .setCreateTime(r.getColumn("create_time", Timestamp.class))
                        .setUpdateTime(r.getColumn("update_time", Timestamp.class))
                        .build())
                .findFirst()
                .map(this::saveTitles)
                .map(this::saveDescription)
                .map(this::saveCastMembers)
                .map(this::saveCrewMembers)
                .orElseThrow(() -> {
                    String n = name.toString();
                    return mode == SaveMode.CREATE ? GrpcException.alreadyExists(n) :
                        version == null ? GrpcException.notFound(n) : GrpcException.etagNotMatching(n);
                });
        });
    }

    private Program saveTitles(Program program) {
        return dbClient.withHandle(h -> {
            PreparedBatch saveBatch = h.prepareBatch("""
                insert into program_title (program_id, ord, title_type, title_language, title_text) values (:program_id, :ord, :title_type, :title_language, :title_text)
                on conflict (program_id, ord) do update set
                    title_type = :title_type,
                    title_language = :title_language,
                    title_text = :title_text
                """);

            ProgramName name = ProgramName.parse(program.getName());

            List<Program.Title> titles = program.getTitlesList();
            for (int i = 0; i < titles.size(); i++) {
                Program.Title title = titles.get(i);
                saveBatch.bind("program_id", name.programId());
                saveBatch.bind("ord", i);
                saveBatch.bind("title_type", title.getType());
                saveBatch.bind("title_language", LanguageTag.parse(title.getLanguage()).toString());
                saveBatch.bind("title_text", title.getText());
                saveBatch.add();
            }
            long saved = Arrays.stream(saveBatch.execute()).filter(i -> i > 0).count();
            if (saved != titles.size()) {
                throw new RuntimeException("could not save titles: " + titles);
            }

            h.createUpdate("""
                    delete from program_title t
                    where t.program_id = :program_id and not (0 <= t.ord and t.ord < :size)
                    """)
                .bind("program_id", name.programId())
                .bind("size", titles.size())
                .execute();
            return program;
        });
    }

    private Program saveDescription(Program program) {
        return dbClient.withHandle(h -> {
            PreparedBatch saveBatch = h.prepareBatch("""
                insert into program_description (program_id, ord, description_type, description_language, description_text) values (:program_id, :ord, :description_type, :description_language, :description_text)
                on conflict (program_id, ord) do update set
                    description_type = :description_type,
                    description_language = :description_language,
                    description_text = :description_text
                """);

            ProgramName name = ProgramName.parse(program.getName());

            List<Program.Description> descriptions = program.getDescriptionsList();
            for (int i = 0; i < descriptions.size(); i++) {
                Program.Description description = descriptions.get(i);
                saveBatch.bind("program_id", name.programId());
                saveBatch.bind("ord", i);
                saveBatch.bind("description_type", description.getType());
                saveBatch.bind("description_language", LanguageTag.parse(description.getLanguage()).toString());
                saveBatch.bind("description_text", description.getText());
                saveBatch.add();
            }
            long saved = Arrays.stream(saveBatch.execute()).filter(i -> i > 0).count();
            if (saved != descriptions.size()) {
                throw new RuntimeException("could not save descriptions: " + descriptions);
            }

            h.createUpdate("""
                    delete from program_description t
                    where t.program_id = :program_id and not (0 <= t.ord and t.ord < :size)
                    """)
                .bind("program_id", name.programId())
                .bind("size", descriptions.size())
                .execute();
            return program;
        });
    }

    private Program saveCastMembers(Program program) {
        return dbClient.withHandle(h -> {
            PreparedBatch saveBatch = h.prepareBatch("""
                insert into program_cast_member (program_id, ord, cast_role, full_name, character_name) values (:program_id, :ord, :cast_role, :full_name, :character_name)
                on conflict (program_id, ord) do update set
                    cast_role = :cast_role,
                    full_name = :full_name,
                    character_name = :character_name
                """);

            ProgramName name = ProgramName.parse(program.getName());

            List<Program.CastMember> castMembers = program.getCastMembersList();
            for (int i = 0; i < castMembers.size(); i++) {
                Program.CastMember castMember = castMembers.get(i);
                saveBatch.bind("program_id", name.programId());
                saveBatch.bind("ord", i);
                saveBatch.bind("cast_role", castMember.getRole());
                saveBatch.bind("full_name", castMember.getFullName());
                saveBatch.bind("character_name", castMember.getCharacterName());
                saveBatch.add();
            }
            long saved = Arrays.stream(saveBatch.execute()).filter(i -> i > 0).count();
            if (saved != castMembers.size()) {
                throw new RuntimeException("could not save descriptions: " + castMembers);
            }

            h.createUpdate("""
                    delete from program_cast_member t
                    where t.program_id = :program_id and not (0 <= t.ord and t.ord < :size)
                    """)
                .bind("program_id", name.programId())
                .bind("size", castMembers.size())
                .execute();
            return program;
        });
    }

    private Program saveCrewMembers(Program program) {
        return dbClient.withHandle(h -> {
            PreparedBatch saveBatch = h.prepareBatch("""
                insert into program_crew_member (program_id, ord, crew_role, full_name) values (:program_id, :ord, :crew_role, :full_name)
                on conflict (program_id, ord) do update set
                    crew_role = :crew_role,
                    full_name = :full_name
                """);

            ProgramName name = ProgramName.parse(program.getName());

            List<Program.CrewMember> crewMembers = program.getCrewMembersList();
            for (int i = 0; i < crewMembers.size(); i++) {
                Program.CrewMember crewMember = crewMembers.get(i);
                saveBatch.bind("program_id", name.programId());
                saveBatch.bind("ord", i);
                saveBatch.bind("crew_role", crewMember.getRole());
                saveBatch.bind("full_name", crewMember.getFullName());
                saveBatch.add();
            }
            long saved = Arrays.stream(saveBatch.execute()).filter(i -> i > 0).count();
            if (saved != crewMembers.size()) {
                throw new RuntimeException("could not save descriptions: " + crewMembers);
            }

            h.createUpdate("""
                    delete from program_crew_member t
                    where t.program_id = :program_id and not (0 <= t.ord and t.ord < :size)
                    """)
                .bind("program_id", name.programId())
                .bind("size", crewMembers.size())
                .execute();
            return program;
        });
    }


    @Transactional
    public void deleteProgram(DeleteProgramRequest request) {
        String name = request.getName();
        ProgramName key = Arguments.parse(name, "name", ProgramName::parse);
        Long version = VersionEtag.parseOptionalVersion(request.getEtag()).orElse(null);
        dbClient.withHandle(h -> h.createQuery("""
                delete from program t where t.program_id = :program_id and (:version is null or t.version = :version)
                returning program_id, version
                """)
            .bind("program_id", key.programId())
            .bind("version", version)
            .mapTo(String.class)
            .findFirst()
            .orElseThrow(() -> version == null ? GrpcException.notFound(name) : GrpcException.etagNotMatching(name)));
    }

    @Transactional(readOnly = true)
    public Program getProgram(GetProgramRequest request) {
        String name = Arguments.requireNonEmpty(request.getName(), "name");
        return getProgram(name).orElseThrow(() -> GrpcException.notFound(name));
    }

    @Transactional(readOnly = true)
    public Optional<Program> getProgram(String name) {
        return getPrograms(List.of(ProgramName.parse(name))).stream().findFirst();
    }

    private List<Program> getPrograms(List<ProgramName> names) {
        Map<ProgramName, Program> programRows = getProgramRows(names);
        Map<ProgramName, List<Program.Title>> titleRows = getTitles(names);
        Map<ProgramName, List<Program.Description>> descriptionRows = getDescriptions(names);
        Map<ProgramName, List<Program.CastMember>> castMemberRows = getCastMembers(names);
        Map<ProgramName, List<Program.CrewMember>> crewMemberRows = getCrewMembers(names);
        List<Program> result = names.stream().map(n -> {
            Program program = programRows.get(n);
            if (program == null) {
                return null;
            }
            Program.Builder b = program.toBuilder();
            return b
                .addAllTitles(titleRows.getOrDefault(n, List.of()))
                .addAllDescriptions(descriptionRows.getOrDefault(n, List.of()))
                .addAllCastMembers(castMemberRows.getOrDefault(n, List.of()))
                .addAllCrewMembers(crewMemberRows.getOrDefault(n, List.of()))
                .build();
        }).filter(Objects::nonNull).toList();
        return result;
    }

    private Map<ProgramName, Program> getProgramRows(List<ProgramName> names) {
        return dbClient.withHandle(h -> h.createQuery("""
                select
                    t.program_id,
                    t.version,
                    t.create_time,
                    t.update_time,
                    t.display_name
                from unnest(:program_ids) with ordinality as x(program_id, ord)
                join program t on t.program_id = x.program_id
                order by x.ord
                """)
            .bind("program_ids", names.stream().map(ProgramName::programId).toArray(String[]::new))
            .map(r -> {
                Program.Builder b = Program.newBuilder();
                String programId = r.getColumn("program_id", String.class);
                ProgramName name = new ProgramName(programId);

                b.setName(name.toString());
                b.setEtag(VersionEtag.format(r.getColumn("version", Long.class)));
                b.setCreateTime(r.getColumn("create_time", Timestamp.class));
                b.setUpdateTime(r.getColumn("update_time", Timestamp.class));

                String displayName = r.getColumn("display_name", String.class);
                if (displayName != null) {
                    b.setDisplayName(displayName);
                }
                return Map.entry(name, b.build());
            })
            .collect(toMap(Map.Entry::getKey, Map.Entry::getValue)));
    }

    private Map<ProgramName, List<Program.Title>> getTitles(List<ProgramName> names) {
        return dbClient.withHandle(h -> h.createQuery("""
                select
                    t.program_id, t.ord, t.title_type, t.title_language, t.title_text
                from unnest(:program_ids) with ordinality as x(program_id, ord)
                join program_title t on t.program_id = x.program_id
                order by t.program_id, t.ord
                """)
            .bind("program_ids", names.stream().map(ProgramName::programId).toArray(String[]::new))
            .map(r -> {
                String programId = r.getColumn("program_id", String.class);
                ProgramName name = new ProgramName(programId);

                Program.Title title = Program.Title.newBuilder()
                    .setType(r.getColumn("title_type", String.class))
                    .setLanguage(r.getColumn("title_language", LanguageTag.class).toString())
                    .setText(r.getColumn("title_text", String.class))
                    .build();
                return Map.entry(name, title);
            })
            .collect(groupingBy(Map.Entry::getKey, mapping(Map.Entry::getValue, toUnmodifiableList()))));
    }

    private Map<ProgramName, List<Program.Description>> getDescriptions(List<ProgramName> names) {
        return dbClient.withHandle(h -> h.createQuery("""
                select
                    t.program_id, t.ord, t.description_type, t.description_language, t.description_text
                from unnest(:program_ids) with ordinality as x(program_id, ord)
                join program_description t on t.program_id = x.program_id
                order by t.program_id, t.ord
                """)
            .bind("program_ids", names.stream().map(ProgramName::programId).toArray(String[]::new))
            .map(r -> {
                String programId = r.getColumn("program_id", String.class);
                ProgramName name = new ProgramName(programId);

                Program.Description description = Program.Description.newBuilder()
                    .setType(r.getColumn("description_type", String.class))
                    .setLanguage(r.getColumn("description_language", LanguageTag.class).toString())
                    .setText(r.getColumn("description_text", String.class))
                    .build();
                return Map.entry(name, description);
            })
            .collect(groupingBy(Map.Entry::getKey, mapping(Map.Entry::getValue, toUnmodifiableList()))));
    }

    private Map<ProgramName, List<Program.CastMember>> getCastMembers(List<ProgramName> names) {
        return dbClient.withHandle(h -> h.createQuery("""
                select
                    t.program_id, t.ord, t.cast_role, t.full_name, t.character_name
                from unnest(:program_ids) with ordinality as x(program_id, ord)
                join program_cast_member t on t.program_id = x.program_id
                order by t.program_id, t.ord
                """)
            .bind("program_ids", names.stream().map(ProgramName::programId).toArray(String[]::new))
            .map(r -> {
                String programId = r.getColumn("program_id", String.class);
                ProgramName name = new ProgramName(programId);

                Program.CastMember.Builder b = Program.CastMember.newBuilder();
                b.setRole(r.getColumn("cast_role", String.class));
                b.setFullName(r.getColumn("full_name", String.class));
                b.setCharacterName(r.getColumn("character_name", String.class));
                return Map.entry(name, b.build());
            })
            .collect(groupingBy(Map.Entry::getKey, mapping(Map.Entry::getValue, toUnmodifiableList()))));
    }

    private Map<ProgramName, List<Program.CrewMember>> getCrewMembers(List<ProgramName> names) {
        return dbClient.withHandle(h -> h.createQuery("""
                select
                    t.program_id, t.ord, t.crew_role, t.full_name
                from unnest(:program_ids) with ordinality as x(program_id, ord)
                join program_crew_member t on t.program_id = x.program_id
                order by t.program_id, t.ord
                """)
            .bind("program_ids", names.stream().map(ProgramName::programId).toArray(String[]::new))
            .map(r -> {
                String programId = r.getColumn("program_id", String.class);
                ProgramName name = new ProgramName(programId);

                Program.CrewMember.Builder b = Program.CrewMember.newBuilder();
                b.setRole(r.getColumn("crew_role", String.class));
                b.setFullName(r.getColumn("full_name", String.class));
                return Map.entry(name, b.build());
            })
            .collect(groupingBy(Map.Entry::getKey, mapping(Map.Entry::getValue, toUnmodifiableList()))));
    }

    @Transactional(readOnly = true)
    public ListProgramsResponse listPrograms(ListProgramsRequest request) {
        ProgramName pageToken = PageTokens.parseOptional(request.getPageToken(), ProgramName.class).orElse(null);
        int pageSize = request.getPageSize() <= 0 ? DEFAULT_PAGE_SIZE : Math.min(MAX_PAGE_SIZE, request.getPageSize());

        return dbClient.withHandle(h -> {
            List<ProgramName> names = h.createQuery("""
                    select
                        t.program_id
                    from program t
                    where
                        (t.program_id > :page_token_program_id or :page_token_program_id is null)
                    order by t.program_id
                    limit :page_size
                    """)
                .bind("page_token_program_id", pageToken == null ? null : pageToken.programId())
                .bind("page_size", pageSize)
                .map(r -> new ProgramName(r.getColumn("program_id", String.class)))
                .list();

            var entities = getPrograms(names);
            int size = names.size();
            String nextPageToken = size != pageSize ? "" : PageTokens.format(names.get(size - 1));
            return ListProgramsResponse.newBuilder()
                .addAllPrograms(entities)
                .setNextPageToken(nextPageToken)
                .build();
        });
    }
}
