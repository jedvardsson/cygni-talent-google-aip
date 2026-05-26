
package se.cygni.talent.gaip.tv;

import se.cygni.talent.gaip.common.Arguments;
import se.cygni.talent.gaip.common.PatchedPathTemplate;

import java.util.Comparator;
import java.util.Map;

public record ProgramName(String programId) implements Comparable<ProgramName> {
    private static final PatchedPathTemplate TEMPLATE = PatchedPathTemplate.create("programs/{program}");

    public static final Comparator<ProgramName> COMPARATOR = Comparator.comparing(ProgramName::programId);

    public ProgramName {
        Arguments.parseProgramId(programId, "program");
    }

    private ProgramName(Map<String, String> map) {
        this(map.get("program"));
    }

    public static ProgramName parse(String name) {
        Map<String, String> m = TEMPLATE.parse(name);
        return new ProgramName(m);
    }

    @Override
    public String toString() {
        return TEMPLATE.instantiate("program", programId);
    }

    @Override
    public int compareTo(ProgramName o) {
        return COMPARATOR.compare(this, o);
    }
}
