package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.ladder.MinerNote;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** A real, running Digital Miner digs around the ladder's ores (needs Tinkers and Mekanism, REAL_MODS=all). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class LadderMinerGameTests {
    private static final TagKey<Block> LADDER_ORES = TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, "ladder_ores"));
    private static final List<String> FREE = List.of("minecraft:coal_ore", "minecraft:copper_ore", "minecraft:nether_quartz_ore",
            "mekanism:osmium_ore", "minecraft:stone", "minecraft:netherrack", "minecraft:dirt");

    private static Block block(String id) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        if (block == null || !ForgeRegistries.BLOCKS.containsKey(new ResourceLocation(id))) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("no block " + id);
        }
        return block;
    }

    private static Field field(Object o, String name) throws ReflectiveOperationException {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) {
                // look in the parent
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static Object call(Object o, String name, Object... args) throws ReflectiveOperationException {
        for (var m : o.getClass().getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                return m.invoke(o, args);
            }
        }
        throw new NoSuchMethodException(name);
    }

    @GameTest(template = "arena", batch = "ladderMiner", timeoutTicks = 600)
    public static void theDigitalMinerDigsAroundLadderOres(GameTestHelper h) {
        if (!ModList.get().isLoaded("mekanism") || !ModList.get().isLoaded("tconstruct")) {
            h.succeed();
            return;
        }
        List<Block> locked = new ArrayList<>();
        ForgeRegistries.BLOCKS.getValues().stream().filter(b -> b.defaultBlockState().is(LADDER_ORES)).forEach(locked::add);
        for (String id : List.of("minecraft:iron_ore", "minecraft:diamond_ore", "btcf:tin_ore", "btcf:deep_iron_ore",
                "btcf:manganese_ore", "tconstruct:cobalt_ore", "btcf:mithril_ore", "btcf:ardite_ore", "minecraft:ancient_debris",
                "btcf:adamantium_ore", "btcf:nm_steel_ore")) {
            h.assertTrue(locked.contains(block(id)), "not in btcf:ladder_ores: " + id);
        }
        h.assertTrue(!locked.contains(block("minecraft:deepslate")) && !locked.contains(block("minecraft:obsidian")),
                "rock and obsidian are not ores");
        h.assertTrue(ForgeRegistries.MENU_TYPES.containsKey(new ResourceLocation(MinerNote.MINER)), "the miner's menu type");

        // two layers of 5 by 5 under the miner: every locked ore and some blocks the miner may take
        List<Block> all = new ArrayList<>(locked);
        FREE.forEach(id -> all.add(block(id)));
        h.assertTrue(all.size() <= 50, "too many blocks for the test area: " + all.size());
        List<BlockPos> at = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            BlockPos rel = new BlockPos(1 + i % 5, 1 + i / 25, 1 + i / 5 % 5);
            at.add(rel);
            h.setBlock(rel, all.get(i));
        }
        BlockPos miner = new BlockPos(3, 4, 3);
        h.setBlock(miner, block(MinerNote.MINER));
        BlockEntity tile = h.getBlockEntity(miner);
        try {
            call(tile, "setRadiusFromPacket", 2);
            call(tile, "setMinYFromPacket", h.absolutePos(new BlockPos(0, 1, 0)).getY());
            call(tile, "setMaxYFromPacket", h.absolutePos(new BlockPos(0, 2, 0)).getY());
            call(tile, "toggleInverse"); // with no filter, inverse mines everything it may
            field(tile, "delayLength").setInt(tile, 1);
            Object energy = field(tile, "energyContainer").get(tile);
            Class<?> amount = Class.forName("mekanism.api.math.FloatingLong");
            Object lots = amount.getMethod("createConst", long.class).invoke(null, 50_000L);
            Runnable refill = () -> {
                try {
                    call(energy, "setEnergy", lots);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            };
            refill.run();
            for (int t = 1; t < 300; t++) {
                h.runAfterDelay(t, refill);
            }
            call(tile, "start");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        h.runAfterDelay(300, () -> {
            List<String> wrong = new ArrayList<>();
            for (int i = 0; i < all.size(); i++) {
                boolean there = h.getBlockState(at.get(i)).is(all.get(i));
                if (there != (i < locked.size())) {
                    wrong.add(ForgeRegistries.BLOCKS.getKey(all.get(i)) + (there ? " was left" : " was taken"));
                }
            }
            h.assertTrue(wrong.isEmpty(), "the miner: " + wrong);
            var player = h.makeMockPlayer();
            h.assertTrue(MinerNote.tellOnce(player) && !MinerNote.tellOnce(player), "the note is said once");
            h.succeed();
        });
    }
}
