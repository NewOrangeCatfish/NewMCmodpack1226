package io.github.neworangecatfish.btcf.worldgen;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mixin.RandomTickingAccessor;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * BTW: a stone brick with nothing solid under it ages under a liquid, on a random tick with 1 chance in 15: mossy under
 * water, cracked under lava (CE 3.1.1, the stone brick and white stone brick blocks' random tick). It is the only source
 * of the mossy and cracked strata and white stone bricks. BlockStateBaseMixin runs the ageing on their random ticks.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BrickAging {
    private BrickAging() {}

    public static final int ONE_IN = 15;

    /** brick, mossy, cracked */
    private static final String[][] KINDS = {
            {"minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks"},
            {"minecraft:deepslate_bricks", "mossy_deepslate_bricks", "minecraft:cracked_deepslate_bricks"},
            {"deep_strata_stone_bricks", "deep_strata_mossy_stone_bricks", "deep_strata_cracked_stone_bricks"},
            {"white_stone_brick_block", "white_stone_brick_mossy", "white_stone_brick_cracked"},
    };

    private static volatile Map<Block, Block[]> map;

    private static Block block(String path) {
        ResourceLocation id = path.contains(":") ? new ResourceLocation(path) : new ResourceLocation(BtcfInfo.MOD_ID, path);
        Block b = ForgeRegistries.BLOCKS.getValue(id);
        return b == null || b == Blocks.AIR ? null : b;
    }

    /** Brick to its mossy and cracked block. Kept only once every block is registered. */
    public static Map<Block, Block[]> map() {
        Map<Block, Block[]> known = map;
        if (known != null) return known;
        Map<Block, Block[]> m = new LinkedHashMap<>();
        for (String[] k : KINDS) {
            Block brick = block(k[0]);
            Block mossy = block(k[1]);
            Block cracked = block(k[2]);
            if (brick != null && mossy != null && cracked != null) m.put(brick, new Block[] {mossy, cracked});
        }
        if (m.size() == KINDS.length) map = m;
        return m;
    }

    public static boolean ages(Block block) {
        return map().containsKey(block);
    }

    /**
     * Makes the bricks take random ticks by setting the block's own flag, once, after registration. Vanilla asks "does this
     * block tick?" for every random pick in every chunk, so nothing of ours is patched into that question.
     */
    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (Block brick : map().keySet()) {
                ((RandomTickingAccessor) brick).btcf$setRandomlyTicking(true);
                brick.getStateDefinition().getPossibleStates().forEach(BlockState::initCache);
            }
        });
    }

    /** What the brick at {@code pos} turns into now, or null if nothing above or below calls for it. */
    public static BlockState aged(ServerLevel level, BlockPos pos, BlockState state) {
        Block[] to = map().get(state.getBlock());
        if (to == null) return null;
        // the liquid above is the rare condition, so it is asked first
        BlockState above = level.getBlockState(pos.above());
        if (!(above.getBlock() instanceof LiquidBlock) || level.getBlockState(pos.below()).isSolid()) return null;
        if (above.getFluidState().is(FluidTags.WATER)) return to[0].defaultBlockState();
        if (above.getFluidState().is(FluidTags.LAVA)) return to[1].defaultBlockState();
        return null;
    }

    public static void randomTick(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        BlockState aged = aged(level, pos, state);
        if (aged != null && random.nextInt(ONE_IN) == 0) level.setBlockAndUpdate(pos, aged);
    }
}
