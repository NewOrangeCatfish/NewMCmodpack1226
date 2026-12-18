package io.github.neworangecatfish.btcf;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class BtcfInfoTest {
    @Test
    void idPrefixesModId() {
        assertEquals("btcf:test", BtcfInfo.id("test"));
    }

    @Test
    void idRejectsEmptyPath() {
        assertThrows(IllegalArgumentException.class, () -> BtcfInfo.id(""));
    }

    @Test
    void modIdMatchesRegex() {
        assertTrue(BtcfInfo.MOD_ID.matches("[a-z][a-z0-9_]{1,63}"));
    }

    /** The expanded mods.toml must declare the same mod id as the code constant. */
    @Test
    void modsTomlDeclaresSameModId() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/META-INF/mods.toml")) {
            assertNotNull(in, "META-INF/mods.toml missing from classpath");
            String toml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(toml.contains("modId=\"" + BtcfInfo.MOD_ID + "\""), "mods.toml modId differs from BtcfInfo.MOD_ID");
            assertFalse(toml.contains("${"), "mods.toml still has unexpanded placeholders");
        }
    }
}
