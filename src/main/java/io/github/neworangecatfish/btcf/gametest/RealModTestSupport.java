package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.create.CreateCompat;
import io.github.neworangecatfish.btcf.techtree.TechTreePack;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * What the GameTests need to stay honest when the real mods are on the classpath (tools/run_gametests.sh with REAL_MODS,
 * docs/threads/real-mods.md). Names no class of any other mod: Create blocks are looked up in the registry.
 */
final class RealModTestSupport {
    private RealModTestSupport() {}

    static boolean create() {
        return CreateCompat.loaded();
    }

    /** A Create creative motor whose shaft comes out of the side facing {@code shaft}. Create must be loaded. */
    static BlockState motor(Direction shaft) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("create", "creative_motor"));
        return block.defaultBlockState().setValue(BlockStateProperties.FACING, shaft);
    }

    /**
     * Turns the pulley at {@code pulley} from its west side: the BTW powered axle, or with Create (which retires the BTW
     * axle network) a creative motor on the pulley's X shaft.
     */
    static void powerPulleyFromWest(GameTestHelper h, BlockPos pulley, BlockState btwSource) {
        h.setBlock(pulley.west(), create() ? motor(Direction.EAST) : btwSource);
    }

    /**
     * Every recipe id the selected tech tree packs switch off ({@code forge:false}), so tests of btcf's own recipes know
     * which ones a mod pack removes on purpose.
     */
    static java.util.Set<ResourceLocation> disabledByPacks(MinecraftServer server) {
        java.util.Set<ResourceLocation> off = new java.util.HashSet<>();
        packRecipes(server).forEach((id, conditions) -> {
            for (JsonElement c : conditions) {
                if (c.getAsJsonObject().get("type").getAsString().equals("forge:false")) {
                    off.add(id);
                }
            }
        });
        return off;
    }

    /** True for recipes the tech tree packs add under their own namespace (not part of the btcf recipe manifest). */
    static boolean packOwned(ResourceLocation id) {
        return id.getNamespace().equals("btcf_techtree");
    }

    /**
     * The recipe files of the selected tech tree packs, id to conditions (empty list: unconditional). A later pack
     * (Tinkers, Create) wins over the main one for the same id, as the pack order does.
     */
    static Map<ResourceLocation, List<JsonElement>> packRecipes(MinecraftServer server) {
        Map<ResourceLocation, List<JsonElement>> out = new LinkedHashMap<>();
        var selected = server.getPackRepository().getSelectedIds();
        String[][] packs = {
                {TechTreePack.PACK_ID, TechTreePack.FOLDER},
                {TechTreePack.TINKERS_PACK_ID, TechTreePack.TINKERS_FOLDER},
                {TechTreePack.CREATE_PACK_ID, TechTreePack.CREATE_FOLDER}};
        for (String[] pack : packs) {
            if (!selected.contains(pack[0])) {
                continue;
            }
            Path root = ModList.get().getModFileById(BtcfInfo.MOD_ID).getFile().findResource(pack[1]).resolve("data");
            try (Stream<Path> walk = Files.walk(root)) {
                for (Path p : (Iterable<Path>) walk.filter(f -> f.toString().endsWith(".json"))::iterator) {
                    String rel = root.relativize(p).toString().replace('\\', '/');
                    String ns = rel.substring(0, rel.indexOf('/'));
                    String rest = rel.substring(ns.length() + 1, rel.length() - 5);
                    if (!rest.startsWith("recipes/")) {
                        continue;
                    }
                    try (Reader r = Files.newBufferedReader(p)) {
                        JsonObject json = JsonParser.parseReader(r).getAsJsonObject();
                        List<JsonElement> conditions = json.has("conditions") ? json.getAsJsonArray("conditions").asList() : List.of();
                        out.put(new ResourceLocation(ns, rest.substring("recipes/".length())), conditions);
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("cannot read pack " + pack[1], e);
            }
        }
        return out;
    }
}
