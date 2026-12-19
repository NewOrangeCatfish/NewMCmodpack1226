package io.github.neworangecatfish.btcf.torch;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Burning infinite torch. Water flowing into it puts it out: it breaks and drops the unlit torch (BTW
 * TorchBlockBurningBase.onFluidFlowIntoBlock). Breaking it any other way drops the burning torch.
 */
public final class InfiniteTorchBlock {
    private InfiniteTorchBlock() {}

    /** The drops of a burning infinite torch: the unlit torch when no tool or entity broke it and water is next to it. */
    static List<ItemStack> drops(LootParams.Builder builder, java.util.function.Supplier<List<ItemStack>> normal) {
        var level = builder.getLevel();
        var origin = builder.getOptionalParameter(LootContextParams.ORIGIN);
        if (origin != null && builder.getOptionalParameter(LootContextParams.TOOL) == null
                && builder.getOptionalParameter(LootContextParams.THIS_ENTITY) == null
                && TorchPairs.waterNear(level, net.minecraft.core.BlockPos.containing(origin))) {
            return List.of(new ItemStack(io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("infinite_unlit_torch").asItem()));
        }
        return normal.get();
    }

    public static final class Standing extends TorchBlock {
        public Standing(Properties p) {
            super(p, ParticleTypes.FLAME);
        }

        @Override
        public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
            return drops(builder, () -> super.getDrops(state, builder));
        }
    }

    public static final class Wall extends WallTorchBlock {
        public Wall(Properties p) {
            super(p, ParticleTypes.FLAME);
        }

        @Override
        public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
            return drops(builder, () -> super.getDrops(state, builder));
        }
    }
}
