package io.github.neworangecatfish.btcf.advancement;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** nm076: every Nightmare achievement that waits for an event has code that sends that event. */
class NightmareAchievementSourcesTest {
    private static final Pattern EVENT = Pattern.compile("\"event\"\\s*:\\s*\"nm_(\\w+)\"");

    @Test
    void everyNightmareAchievementEventIsSentByTheCode() throws IOException {
        TreeSet<String> events = new TreeSet<>();
        for (Path file : files(Path.of("src/main/resources/data/btcf_nightmare/advancements"))) {
            Matcher m = EVENT.matcher(Files.readString(file));
            while (m.find()) {
                events.add(m.group(1));
            }
        }
        assertTrue(events.size() > 30, "found " + events.size() + " events");
        StringBuilder code = new StringBuilder();
        for (Path file : files(Path.of("src/main/java/io/github/neworangecatfish/btcf"))) {
            if (!file.toString().contains("gametest")) {
                code.append(Files.readString(file));
            }
        }
        List<String> silent = new ArrayList<>();
        for (String event : events) {
            // some ids end in a number that the code appends (the merchant levels)
            String stem = event.replaceAll("_\\d+$", "_");
            if (code.indexOf("\"" + event + "\"") < 0 && code.indexOf("\"nm_" + event + "\"") < 0
                    && (stem.equals(event) || code.indexOf("\"" + stem + "\"") < 0)) {
                silent.add(event);
            }
        }
        assertTrue(silent.isEmpty(), "no code sends: " + silent);
    }

    private static List<Path> files(Path root) throws IOException {
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(Files::isRegularFile).toList();
        }
    }
}
