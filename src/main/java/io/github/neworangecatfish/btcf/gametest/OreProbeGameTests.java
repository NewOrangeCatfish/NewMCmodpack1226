package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPOutputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Generates real overworld and Nether terrain in the headless server and writes every block of the sampled chunks to a
 * file, for tools/ore_probe/analyze.py to count. It only works when {@code BTCF_ORE_PROBE} names the output file
 * (tools/ore_probe/run.sh); in a normal test run it passes at once. Test tooling for the ore numbers of the proposed
 * pickaxe ladder, not part of the mod.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OreProbeGameTests {
    /** Areas per dimension and chunks along one side of an area. */
    private static final int AREAS = 12;
    private static final int SIDE = 8;
    /** Blocks between the corners of two areas, so that they sample different biomes. */
    private static final int SPACING = 3200;

    @GameTest(template = "arena", batch = "oreProbe", timeoutTicks = 400)
    public static void oreProbe(GameTestHelper h) {
        String out = System.getenv("BTCF_ORE_PROBE");
        if (out != null) {
            ResourceKey<Level> over = ResourceKey.create(Registries.DIMENSION, new ResourceLocation("oreprobe", "over"));
            ServerLevel overworld = h.getLevel().getServer().getLevel(over);
            ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
            h.assertTrue(overworld != null && nether != null, "probe dimension or Nether is missing (build with -PoreProbe)");
            try {
                dump(overworld, -64, 256, Path.of(out + ".overworld.bin.gz"));
                dump(nether, 0, 128, Path.of(out + ".nether.bin.gz"));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        h.succeed();
    }

    /**
     * Header: a JSON line. Then per chunk: area, chunk x, chunk z (ints) and one byte per block, y outermost, then z,
     * then x. The byte is an index into the palette, which is appended at the end as a JSON array (with its length).
     */
    private static void dump(ServerLevel level, int minY, int maxY, Path file) throws IOException {
        List<String> palette = new ArrayList<>(List.of("rock", "air", "water", "lava"));
        Files.createDirectories(file.toAbsolutePath().getParent());
        long start = System.nanoTime();
        try (DataOutputStream data = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(file))))) {
            data.write(("{\"seed\":" + level.getSeed() + ",\"generator\":\""
                    + level.getChunkSource().getGenerator().getClass().getSimpleName() + "\",\"minY\":" + minY + ",\"maxY\":" + maxY
                    + ",\"areas\":" + AREAS + ",\"side\":" + SIDE + "}\n").getBytes(StandardCharsets.UTF_8));
            byte[] blocks = new byte[(maxY - minY) * 256];
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int area = 0; area < AREAS; area++) {
                int baseX = ((area % 4) * SPACING + 1600) >> 4;
                int baseZ = ((area / 4) * SPACING + 1600) >> 4;
                for (int cx = baseX; cx < baseX + SIDE; cx++) {
                    for (int cz = baseZ; cz < baseZ + SIDE; cz++) {
                        ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.FULL, true);
                        int i = 0;
                        for (int y = minY; y < maxY; y++) {
                            for (int z = 0; z < 16; z++) {
                                for (int x = 0; x < 16; x++) {
                                    blocks[i++] = (byte) category(chunk.getBlockState(pos.set(x, y, z)), palette);
                                }
                            }
                        }
                        data.writeInt(area);
                        data.writeInt(cx);
                        data.writeInt(cz);
                        data.write(blocks);
                    }
                }
                System.out.println("[ore-probe] " + level.dimension().location() + " area " + (area + 1) + "/" + AREAS + " after "
                        + (System.nanoTime() - start) / 1_000_000_000L + " s");
            }
            data.writeInt(-1);
            String names = "[\"" + String.join("\",\"", palette) + "\"]";
            data.write(names.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static int category(BlockState state, List<String> palette) {
        if (state.isAir()) {
            return 1;
        }
        if (!state.getFluidState().isEmpty() && state.canBeReplaced()) {
            return state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA) ? 3 : 2;
        }
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        String name = id.toString();
        String path = id.getPath();
        if (!(path.endsWith("_ore") || path.equals("ancient_debris") || path.endsWith("_glazed_terracotta")
                || (path.startsWith("raw_") && path.endsWith("_block")))) {
            return 0;
        }
        int index = palette.indexOf(name);
        if (index < 0) {
            palette.add(name);
            index = palette.size() - 1;
        }
        return index;
    }
}
