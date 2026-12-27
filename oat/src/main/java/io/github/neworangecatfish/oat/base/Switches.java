package io.github.neworangecatfish.oat.base;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * Which parts and fixes are on. No Minecraft classes, so that it can run before the game loads and in plain unit tests.
 *
 * <p>A fix is on when its part's switch and its own switch are true and none of the mods that already do its job is installed.
 */
public final class Switches {
    /** Fixed, so that each part has its own files and no two part threads edit the same one. */
    public static final List<String> PARTS = List.of("base", "mobs", "world", "memory", "drawing", "hiding", "startup", "create", "mekanism");

    /** part.fix to the ids of mods that already do that job. */
    private final Map<String, List<String>> fixes = new LinkedHashMap<>();
    private final Properties user;
    private final Predicate<String> installed;
    private final Set<String> forcedOff;

    /**
     * @param user      the values from config/oat.properties (missing means on)
     * @param installed whether a mod with this id is installed
     * @param forcedOff keys ("all", a part or part.fix) switched off for this start only, used for measuring
     */
    public Switches(Map<String, Map<String, String>> declared, Properties user, Predicate<String> installed, Set<String> forcedOff) {
        for (String part : PARTS) {
            declared.getOrDefault(part, Map.of()).forEach((fix, mods) -> fixes.put(part + "." + fix,
                    Arrays.stream(mods.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList()));
        }
        this.user = user;
        this.installed = installed;
        this.forcedOff = forcedOff;
    }

    /** The declarations inside the jar: oat/switches/&lt;part&gt;.properties. */
    public static Map<String, Map<String, String>> declarations() {
        Map<String, Map<String, String>> all = new LinkedHashMap<>();
        for (String part : PARTS) {
            Properties p = new Properties();
            String path = "/oat/switches/" + part + ".properties";
            try (InputStream in = Switches.class.getResourceAsStream(path)) {
                if (in == null) {
                    throw new IllegalStateException("missing " + path);
                }
                p.load(in);
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            Map<String, String> fixes = new TreeMap<>();
            p.stringPropertyNames().forEach(n -> fixes.put(n, p.getProperty(n)));
            all.put(part, fixes);
        }
        return all;
    }

    /**
     * Adds lines at the end of the user's config file, on a line of their own. A file edited by hand may not end with a line
     * break; without one the added text would become part of the last value, and a "false" there would no longer read as off.
     */
    public static void append(Path file, String text) throws IOException {
        boolean open = false;
        if (Files.exists(file)) {
            byte[] now = Files.readAllBytes(file);
            open = now.length > 0 && now[now.length - 1] != '\n';
        }
        Files.createDirectories(file.getParent());
        Files.writeString(file, open ? "\n" + text : text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    public boolean declared(String key) {
        return fixes.containsKey(key);
    }

    /** "part.fix" keys, in the order of {@link #PARTS}. */
    public List<String> keys() {
        return new ArrayList<>(fixes.keySet());
    }

    public boolean enabled(String key) {
        return reasonOff(key) == null;
    }

    /** Why the fix is off, or null when it is on. */
    public String reasonOff(String key) {
        List<String> conflicts = fixes.get(key);
        if (conflicts == null) {
            return "not declared";
        }
        String part = key.substring(0, key.indexOf('.'));
        if (forcedOff.contains("all") || forcedOff.contains(part) || forcedOff.contains(key)) {
            return "switched off for this start";
        }
        if (!on(part)) {
            return "part '" + part + "' is off in the config";
        }
        if (!on(key)) {
            return "off in the config";
        }
        for (String mod : conflicts) {
            if (installed.test(mod)) {
                return "'" + mod + "' is installed and does this job";
            }
        }
        return null;
    }

    private boolean on(String key) {
        return !"false".equalsIgnoreCase(user.getProperty(key, "true").trim());
    }

    /** The lines that are missing from the user's config file, so that every switch can be found there. */
    public List<String> missingLines() {
        List<String> lines = new ArrayList<>();
        for (String part : PARTS) {
            if (!user.containsKey(part)) {
                lines.add(part + "=true");
            }
            for (String key : fixes.keySet()) {
                if (key.startsWith(part + ".") && !user.containsKey(key)) {
                    lines.add(key + "=true");
                }
            }
        }
        return lines;
    }
}
