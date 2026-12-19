package io.github.neworangecatfish.btcf.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Every feature row has a status from the allowed set, and docs/GAPS.md exists. */
class FeatureAuditTest {
    private static final Set<String> ALLOWED =
            Set.of("done", "needs-playtest", "wip", "missing", "ported-differently", "skip");
    private static final Path DIR = Path.of("docs", "features");

    @Test
    void everyRowHasAnAllowedStatus() throws IOException {
        int rows = 0;
        try (Stream<Path> files = Files.list(DIR)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".tsv")).toList()) {
                if (f.getFileName().toString().equals("changelog-areas.tsv")) continue;
                List<String> lines = Files.readAllLines(f);
                for (String line : lines.subList(1, lines.size())) {
                    if (line.isBlank()) continue;
                    String status = line.split("\t", -1)[0];
                    assertTrue(ALLOWED.contains(status), f + ": bad status '" + status + "'");
                    rows++;
                }
            }
        }
        assertTrue(rows > 2000, "audited rows: " + rows);
    }

    @Test
    void gapsListExists() throws IOException {
        String gaps = Files.readString(Path.of("docs", "GAPS.md"));
        assertTrue(gaps.contains("missing"));
        assertEquals(-1, gaps.indexOf("todo"), "no row may stay todo");
    }
}
