package io.github.neworangecatfish.btcf.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.core.guide.GuideBook;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The starter book file: parses, every chapter has text, and it covers the topics the owner asked for. */
class GuideBookTest {
    private static GuideBook starter() throws IOException {
        Path p = Path.of("").toAbsolutePath().resolve("src/main/resources/assets/btcf/guide/starter.json");
        return GuideBook.parse("starter", JsonParser.parseString(Files.readString(p)).getAsJsonObject());
    }

    @Test
    void everyChapterHasAnIdATitleAndText() throws IOException {
        GuideBook b = starter();
        assertTrue(b.chapters().size() >= 6, "chapters " + b.chapters().size());
        Set<String> ids = new HashSet<>();
        for (var c : b.chapters()) {
            assertTrue(ids.add(c.id()), "duplicate chapter id " + c.id());
            assertFalse(c.title().isBlank());
            assertTrue(c.text().size() >= 2, c.id() + " has too little text");
            assertTrue(c.icon().isEmpty() || c.icon().matches("[a-z0-9_.-]+:[a-z0-9_/.-]+"), "bad icon id " + c.icon());
            for (String line : c.text()) {
                assertFalse(line.isBlank(), "blank paragraph in " + c.id());
            }
        }
    }

    @Test
    void theBookCoversWhatTheOwnerAskedFor() throws IOException {
        GuideBook b = starter();
        String all = String.join("\n", b.chapters().stream().flatMap(c -> c.text().stream()).toList()).toLowerCase();
        for (String id : new String[] {"first_night", "hardmode", "tinkers_start", "ladder", "create"}) {
            assertTrue(b.chapterIndex(id) >= 0, "missing chapter " + id);
        }
        assertTrue(all.contains("3 days"), "the hardmode warning of 3 days");
        assertTrue(all.contains("pattern") && all.contains("part builder") && all.contains("work stump"), "the Tinkers start chain");
        assertTrue(all.contains("guide slot"), "explains the guide slot");
        assertEquals(-1, b.chapterIndex("nope"));
    }
}
