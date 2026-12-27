package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.snow.SnowEvents;
import io.github.neworangecatfish.btcf.snow.SnowRules;
import io.github.neworangecatfish.btcf.worldgen.BrickAging;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The checks that were made cheaper (part 1 of the optimization plan) still answer as before. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class SlowSpotGameTests {
    /** The leaves answer is kept on the block state, so a tag reload (/reload, another server) has to drop it. */
    @GameTest(template = "empty", batch = "slowSpotsLeafTags")
    public static void passableLeavesFollowATagReload(GameTestHelper h) {
        BlockPos rel = new BlockPos(2, 2, 2);
        BlockPos abs = h.absolutePos(rel);
        var level = h.getLevel();
        h.setBlock(rel, Blocks.SPONGE);
        BlockState sponge = level.getBlockState(abs);
        h.assertTrue(!solidlyEmpty(h, sponge, abs), "a sponge collides");

        Map<TagKey<Block>, List<Holder<Block>>> before = new HashMap<>();
        BuiltInRegistries.BLOCK.getTags().forEach(p -> before.put(p.getFirst(), p.getSecond().stream().toList()));
        Map<TagKey<Block>, List<Holder<Block>>> withSponge = new HashMap<>(before);
        List<Holder<Block>> leaves = new ArrayList<>(before.get(BlockTags.LEAVES));
        leaves.add(Blocks.SPONGE.builtInRegistryHolder());
        withSponge.put(BlockTags.LEAVES, leaves);
        try {
            bind(h, withSponge);
            h.assertTrue(solidlyEmpty(h, sponge, abs), "tagged as leaves, it lets things through");
        } finally {
            bind(h, before);
        }
        h.assertTrue(!solidlyEmpty(h, sponge, abs), "and collides again once the tag is gone");
        h.succeed();
    }

    private static boolean solidlyEmpty(GameTestHelper h, BlockState state, BlockPos abs) {
        boolean withContext = state.getCollisionShape(h.getLevel(), abs, CollisionContext.empty()).isEmpty();
        boolean cached = state.getCollisionShape(h.getLevel(), abs).isEmpty();
        h.assertTrue(withContext == cached, "both lookups agree");
        return withContext;
    }

    private static void bind(GameTestHelper h, Map<TagKey<Block>, List<Holder<Block>>> tags) {
        BuiltInRegistries.BLOCK.bindTags(tags);
        MinecraftForge.EVENT_BUS.post(new TagsUpdatedEvent(h.getLevel().registryAccess(), false, false));
    }

    /** Stone bricks still take random ticks and age through the block state's own random tick, the way the world calls it. */
    @GameTest(template = "empty", batch = "slowSpotsBricks")
    public static void bricksStillAgeOnTheStatesRandomTick(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos rel = new BlockPos(2, 2, 2);
        BlockPos abs = h.absolutePos(rel);
        for (Block brick : BrickAging.map().keySet()) {
            h.assertTrue(brick.defaultBlockState().isRandomlyTicking(), brick + " takes random ticks");
        }
        h.assertTrue(!Blocks.STONE.defaultBlockState().isRandomlyTicking(), "stone still does not");
        h.setBlock(rel.below(), Blocks.AIR);
        h.setBlock(rel, Blocks.STONE_BRICKS);
        h.setBlock(rel.above(), Blocks.WATER);
        // 1 chance in 15 a tick: 2000 ticks all failing has a chance of about 1e-60
        for (int i = 0; i < 2000 && level.getBlockState(abs).is(Blocks.STONE_BRICKS); i++) {
            level.getBlockState(abs).randomTick(level, abs, level.getRandom());
        }
        h.assertTrue(level.getBlockState(abs).is(Blocks.MOSSY_STONE_BRICKS), "mossy under water: " + level.getBlockState(abs));
        h.setBlock(rel.above(), Blocks.AIR);
        h.setBlock(rel, Blocks.AIR);
        h.succeed();
    }

    /** Every height of snow slows a walker by the same factor as before the lookup was made cheaper. */
    @GameTest(template = "empty", batch = "slowSpotsSnow")
    public static void everySnowHeightSlowsTheSameAmount(GameTestHelper h) {
        BlockPos rel = new BlockPos(2, 2, 2);
        h.setBlock(rel.below(), Blocks.STONE);
        var pig = h.spawn(EntityType.PIG, rel);
        pig.setNoAi(true);
        BlockPos abs = h.absolutePos(rel);
        var events = new SnowEvents();
        for (int layers = 1; layers <= 8; layers++) {
            h.setBlock(rel, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers));
            // the snow's own collision box is one layer lower than the layers it shows
            pig.setPos(abs.getX() + 0.5, abs.getY() + (layers - 1) / 8.0, abs.getZ() + 0.5);
            pig.setOnGround(true);
            pig.setDeltaMovement(1.0, 0.0, 1.0);
            events.onTick(new LivingEvent.LivingTickEvent(pig));
            double want = SnowRules.slowdown(layers);
            h.assertTrue(Math.abs(pig.getDeltaMovement().x - want) < 1.0e-9 && Math.abs(pig.getDeltaMovement().z - want) < 1.0e-9,
                    layers + " layers: " + pig.getDeltaMovement() + ", wanted " + want);
        }
        pig.discard();
        h.setBlock(rel, Blocks.AIR);
        h.succeed();
    }
}
