package io.github.neworangecatfish.btcf.worldgen;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * BTW: a mob spawner slowly turns the cobblestone around it mossy (CE 3.1.1, the spawner tile entity's update: one try in
 * 1200 ticks, one random block of the 9 x 6 x 9 from one below to four above). Loose cobblestone turns into the solid
 * mossy block too. It is the only source of the mossy strata and white cobblestone.
 */
public final class SpawnerMoss {
    private SpawnerMoss() {}

    public static final int ONE_IN = 1200;

    private static final String[][] PAIRS = {
            {"minecraft:cobblestone", "minecraft:mossy_cobblestone"},
            {"loose_cobblestone", "minecraft:mossy_cobblestone"},
            {"minecraft:cobbled_deepslate", "mossy_cobbled_deepslate"},
            {"loose_cobbled_deepslate", "mossy_cobbled_deepslate"},
            {"deep_strata_cobblestone", "deep_strata_mossy_cobblestone"},
            {"loose_deep_strata_cobblestone", "deep_strata_mossy_cobblestone"},
            {"white_cobblestone", "mossy_white_cobble"},
            {"loose_white_cobble", "mossy_white_cobble"},
    };

    private static Map<Block, Block> map;

    private static Block block(String path) {
        ResourceLocation id = path.contains(":") ? new ResourceLocation(path) : new ResourceLocation(BtcfInfo.MOD_ID, path);
        Block b = ForgeRegistries.BLOCKS.getValue(id);
        return b == null || b == Blocks.AIR ? null : b;
    }

    public static synchronized Map<Block, Block> map() {
        if (map == null) {
            Map<Block, Block> m = new LinkedHashMap<>();
            for (String[] p : PAIRS) {
                Block from = block(p[0]);
                Block to = block(p[1]);
                if (from != null && to != null) m.put(from, to);
            }
            map = m;
        }
        return map;
    }

    /** One server tick of a spawner. */
    public static void tick(ServerLevel level, BlockPos spawner) {
        RandomSource random = level.random;
        if (random.nextInt(ONE_IN) != 0 || !level.hasChunksAt(spawner.offset(-4, -1, -4), spawner.offset(4, 4, 4))) return;
        convert(level, spawner.offset(random.nextInt(9) - 4, random.nextInt(6) - 1, random.nextInt(9) - 4));
    }

    /** Turns the block at {@code pos} mossy if it is one that can. */
    public static boolean convert(ServerLevel level, BlockPos pos) {
        Block mossy = map().get(level.getBlockState(pos).getBlock());
        return mossy != null && level.setBlockAndUpdate(pos, mossy.defaultBlockState());
    }
}
