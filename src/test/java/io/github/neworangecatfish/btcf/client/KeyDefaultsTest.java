package io.github.neworangecatfish.btcf.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** One press must not do two things: no two of the mod's keys may share a default (G once opened the guide and sped up time). */
class KeyDefaultsTest {
    @Test
    void noTwoModKeysShareADefault() throws IOException {
        Map<String, String> used = new HashMap<>();
        List<Path> sources;
        try (Stream<Path> walk = Files.walk(Path.of("src/main/java"))) {
            sources = walk.filter(p -> p.toString().endsWith(".java")).toList();
        }
        Pattern key = Pattern.compile("GLFW\\.GLFW_KEY_(\\w+)");
        for (Path source : sources) {
            String text = Files.readString(source);
            if (!text.contains("new KeyMapping(")) {
                continue;
            }
            Matcher m = key.matcher(text);
            while (m.find()) {
                String other = used.put(m.group(1), source.getFileName().toString());
                assertNull(other, "key " + m.group(1) + " is a default in both " + other + " and " + source.getFileName());
            }
        }
        assertFalse(used.isEmpty(), "no key defaults found: has the test lost the sources?");
    }
}
