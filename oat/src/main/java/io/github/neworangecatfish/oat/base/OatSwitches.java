package io.github.neworangecatfish.oat.base;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.LoadingModList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The switches of this game: config/oat.properties plus the installed mods. Read once, when the first mixin config loads,
 * so a changed switch needs a restart. {@code -Doat.off=all} or {@code -Doat.off=mobs,world.spawn} switches things off for
 * one start without touching the file; the measuring runs use it to compare with and without.
 */
public final class OatSwitches {
    private static final Logger LOG = LogManager.getLogger("oat");
    private static Switches switches;

    private OatSwitches() {}

    public static synchronized Switches get() {
        if (switches == null) {
            switches = load(FMLPaths.CONFIGDIR.get().resolve("oat.properties"));
        }
        return switches;
    }

    /** Shorthand for event based fixes: {@code if (OatSwitches.on("mobs.example")) ...} */
    public static boolean on(String key) {
        return get().enabled(key);
    }

    private static Switches load(Path file) {
        Properties user = new Properties();
        try {
            if (Files.exists(file)) {
                try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    user.load(in);
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            LOG.warn("Could not read {}, every switch stays on: {}", file, e.toString());
        }
        Set<String> off = Arrays.stream(System.getProperty("oat.off", "").split(",")).map(String::trim)
                .filter(s -> !s.isEmpty()).collect(Collectors.toSet());
        Switches s = new Switches(Switches.declarations(), user,
                id -> LoadingModList.get() != null && LoadingModList.get().getModFileById(id) != null, off);
        write(file, s.missingLines());
        s.keys().stream().filter(k -> !s.enabled(k)).forEach(k -> LOG.info("{} is off: {}", k, s.reasonOff(k)));
        return s;
    }

    private static void write(Path file, List<String> missing) {
        if (missing.isEmpty()) {
            return;
        }
        try {
            StringBuilder text = new StringBuilder();
            if (!Files.exists(file)) {
                text.append("# OAT switches. true = on, false = off. A part that is off switches all its fixes off.\n")
                        .append("# A fix also turns itself off when another mod already does its job. Restart the game after a change.\n");
            }
            missing.forEach(l -> text.append(l).append('\n'));
            Files.createDirectories(file.getParent());
            Files.writeString(file, text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            LOG.warn("Could not write {}: {}", file, e.toString());
        }
    }
}
