package io.github.neworangecatfish.btcf.side;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * A dedicated server has no client classes (the production server jar lacks {@code net.minecraft.client}). Common code must
 * not touch them. This reads every compiled class of the mod, collects each string of its constant pool (class names, member
 * descriptors, signatures) and checks that only classes in a {@code client} package, the JEI plugin and the few classes that
 * start client code through {@code DistExecutor} or a client-only mixin mention client classes or our own client packages.
 * The GameTest server runs with client classes on its classpath, so it can not catch this itself.
 */
class SideSeparationTest {
    private static final String[] CLIENT_PREFIXES = {"net/minecraft/client/", "com/mojang/blaze3d/", "net/minecraftforge/client/"};

    /** Classes allowed to mention client code, because they only do so inside {@code DistExecutor} lambdas or a client-only mixin. */
    private static final Set<String> DIST_EXECUTOR_SITES = Set.of(
            "net/BtcfNetwork", "net/ClientStatusHandler", "guide/GuideNetwork", "guide/GuideBookItem", "mob/MobNetwork", "fx/BtcfFx", "endgame/net/EndgameNetwork", "nightmare/glitch/GlitchNetwork", "mixin/WolfModelMixin", "mixin/VillagerProfessionLayerMixin", "mixin/CreativeModeInventoryScreenMixin", "mixin/QuadrupedModelKickMixin",
            "mixin/HumanoidModelFatMixin", "mixin/HumanoidArmorLayerFatMixin", "mixin/GuiHeartsMixin", "mixin/LightTextureMixin", "mixin/PotionParticlesMixin", "mixin/MouseHandlerMixin", "mixin/GhastTranslucentMixin", "mixin/TitleScreenMixin", "mixin/TimerMixin", "mixin/ClientLevelSkyMixin", "mixin/LevelRendererSlimeRainMixin", "mixin/LevelRendererSkyMixin", "mixin/WaterDropParticleSlimeMixin", "mixin/InventoryScreenGuideMixin", "mixin/RecipeBookComponentAccessor",
            "mixin/AdvancementsScreenMixin", "mixin/AdvancementTabMixin", "mixin/AdvancementWidgetMixin", "mixin/ForgeGuiFoodMixin",
            "mixin/LivingEntityRendererEclipseMixin", "mixin/EyesLayerEclipseMixin", "mixin/HorseMarkingEclipseMixin", "mixin/SlimeOuterLayerEclipseMixin", "mixin/SwordBlockPoseMixin",
            "create/kinetic/CreateBootstrap" /* names create/client only behind FMLEnvironment.dist == CLIENT */,
            "tinkers/LadderFluids" /* FluidType.initializeClient: Forge calls it only on a client */);

    private static final String ROOT = "io/github/neworangecatfish/btcf/";

    private static boolean isClientPackage(String rel) {
        return rel.startsWith("client/") || rel.contains("/client/") || rel.startsWith("jei/");
    }

    @Test
    void commonClassesDoNotReferenceClientClasses() throws IOException {
        Path root = Path.of(System.getProperty("user.dir"), "build", "sourceSets", "main", ROOT);
        assertFalse(!Files.isDirectory(root), "compiled classes not found at " + root);
        List<String> bad = new ArrayList<>();
        int classes = 0;
        try (Stream<Path> files = Files.walk(root)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".class"))::iterator) {
                classes++;
                String rel = root.relativize(f).toString().replace('\\', '/').replaceAll("\\.class$", "").replaceAll("\\$.*$", "");
                if (isClientPackage(rel)) continue;
                Set<String> hits = new TreeSet<>();
                for (String s : constantStrings(f)) {
                    for (String p : CLIENT_PREFIXES) if (s.contains(p)) hits.add(p + "...");
                    // our own client packages: ".../btcf/client/", ".../btcf/<x>/client/"
                    int i = s.indexOf(ROOT);
                    if (i >= 0) {
                        String target = s.substring(i + ROOT.length());
                        if (target.startsWith("client/") || target.startsWith("jei/") || target.matches("[a-z]+(/[a-z]+)?/client/.*")) hits.add("our client package: " + target.replaceAll("[;)].*", ""));
                    }
                }
                if (!hits.isEmpty() && !DIST_EXECUTOR_SITES.contains(rel)) bad.add(rel + " -> " + hits);
            }
        }
        assertFalse(classes < 300, "scanned too few classes: " + classes);
        assertEquals(List.of(), bad, "common classes that reference client classes (use DistExecutor or move them to a client package)");
    }

    /** A mixin that touches client classes must be in the config's "client" list, or a dedicated server fails to apply it. */
    @Test
    void clientMixinsAreInTheClientList() throws IOException {
        Path cfg = Path.of(System.getProperty("user.dir"), "src", "main", "resources", "btcf.mixins.json");
        var json = com.google.gson.JsonParser.parseString(Files.readString(cfg)).getAsJsonObject();
        Set<String> common = new TreeSet<>();
        json.getAsJsonArray("mixins").forEach(e -> common.add(e.getAsString()));
        Path root = Path.of(System.getProperty("user.dir"), "build", "sourceSets", "main", ROOT, "mixin");
        List<String> bad = new ArrayList<>();
        for (String m : common) {
            for (String s : constantStrings(root.resolve(m + ".class"))) {
                for (String p : CLIENT_PREFIXES) if (s.contains(p)) bad.add(m + " mentions " + p);
                if (s.contains(ROOT + "client/") || s.matches(".*" + ROOT + "[a-z]+(/[a-z]+)?/client/.*")) bad.add(m + " mentions our client package");
            }
        }
        assertEquals(List.of(), bad, "common mixins that reference client classes");
        assertFalse(json.getAsJsonArray("client").size() == 0, "the client mixin list is empty");
    }

    /** A mixin class that is not in the config is silently never applied (it happened to FireBlockMixin after a merge). */
    @Test
    void everyMixinClassIsListedInTheConfig() throws IOException {
        Path cfg = Path.of(System.getProperty("user.dir"), "src", "main", "resources", "btcf.mixins.json");
        var json = com.google.gson.JsonParser.parseString(Files.readString(cfg)).getAsJsonObject();
        Set<String> listed = new TreeSet<>();
        for (String key : new String[] {"mixins", "client", "server"}) {
            if (json.has(key)) json.getAsJsonArray(key).forEach(e -> listed.add(e.getAsString()));
        }
        Set<String> present = new TreeSet<>();
        try (Stream<Path> files = Files.list(Path.of(System.getProperty("user.dir"), "build", "sourceSets", "main", ROOT, "mixin"))) {
            files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".class") && !n.contains("$"))
                    .forEach(n -> present.add(n.substring(0, n.length() - 6)));
        }
        assertEquals(present, listed, "mixin classes and btcf.mixins.json differ");
    }

    @Test
    void clientEventSubscribersAreClientOnly() throws IOException {
        Path root = Path.of(System.getProperty("user.dir"), "build", "sourceSets", "main", ROOT);
        List<String> bad = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".class"))::iterator) {
                String rel = root.relativize(f).toString().replace('\\', '/').replaceAll("\\.class$", "");
                if (!isClientPackage(rel) || rel.startsWith("jei/")) continue;
                Set<String> strings = new TreeSet<>(constantStrings(f));
                boolean subscribes = strings.contains("Lnet/minecraftforge/fml/common/Mod$EventBusSubscriber;");
                boolean clientOnly = strings.contains("Lnet/minecraftforge/api/distmarker/Dist;") && strings.contains("CLIENT");
                if (subscribes && !clientOnly) bad.add(rel);
            }
        }
        assertEquals(List.of(), bad, "@Mod.EventBusSubscriber classes in client packages must say value = Dist.CLIENT");
    }

    /** Every Utf8 constant of a class file. */
    static List<String> constantStrings(Path file) throws IOException {
        List<String> out = new ArrayList<>();
        try (InputStream in = Files.newInputStream(file); DataInputStream d = new DataInputStream(in)) {
            d.readInt(); // magic
            d.readUnsignedShort();
            d.readUnsignedShort();
            int count = d.readUnsignedShort();
            for (int i = 1; i < count; i++) {
                int tag = d.readUnsignedByte();
                switch (tag) {
                    case 1 -> out.add(d.readUTF());
                    case 3, 4, 9, 10, 11, 12, 17, 18 -> d.skipBytes(4);
                    case 5, 6 -> { d.skipBytes(8); i++; }
                    case 7, 8, 16, 19, 20 -> d.skipBytes(2);
                    case 15 -> d.skipBytes(3);
                    default -> throw new IOException("bad constant tag " + tag + " in " + file);
                }
            }
        }
        return out;
    }
}
