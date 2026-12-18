package io.github.neworangecatfish.nbtw;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class NbtwInfoTest {
    @Test
    void idPrefixesModId() {
        assertEquals("nbtw:test", NbtwInfo.id("test"));
    }

    @Test
    void idRejectsEmptyPath() {
        assertThrows(IllegalArgumentException.class, () -> NbtwInfo.id(""));
    }

    @Test
    void modIdMatchesRegex() {
        assertTrue(NbtwInfo.MOD_ID.matches("[a-z][a-z0-9_]{1,63}"));
    }

    /** The expanded mods.toml must declare the same mod id as the code constant. */
    @Test
    void modsTomlDeclaresSameModId() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/META-INF/mods.toml")) {
            assertNotNull(in, "META-INF/mods.toml missing from classpath");
            String toml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(toml.contains("modId=\"" + NbtwInfo.MOD_ID + "\""), "mods.toml modId differs from NbtwInfo.MOD_ID");
            assertFalse(toml.contains("${"), "mods.toml still has unexpanded placeholders");
        }
    }
}
