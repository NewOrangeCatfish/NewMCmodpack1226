package io.github.neworangecatfish.btcf.mite;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Walks to a torch or lit pumpkin close by and knocks the light out. The torch drops, so nothing is lost. Does nothing when
 * mob griefing is off.
 */
public class SnuffLightGoal extends Goal {
    public static final TagKey<Block> LIGHTS = TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, "shadow_snuffs"));
    private static final int RANGE = 8;

    private final Shadow shadow;
    private BlockPos light;
    private int ticks;

    public SnuffLightGoal(Shadow shadow) {
        this.shadow = shadow;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (shadow.getRandom().nextInt(reducedTickDelay(20)) != 0 || !ForgeEventFactory.getMobGriefingEvent(shadow.level(), shadow)) {
            return false;
        }
        light = findLight(shadow.level(), shadow.blockPosition());
        return light != null;
    }

    /** The nearest light within 8 blocks sideways and 4 up or down, or null. */
    public static BlockPos findLight(Level level, BlockPos from) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-RANGE, -4, -RANGE), from.offset(RANGE, 4, RANGE))) {
            if (level.hasChunkAt(pos) && level.getBlockState(pos).is(LIGHTS)) {
                double distance = pos.distSqr(from);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    /** Puts out the light at {@code pos}; a lit pumpkin loses its torch. */
    public static boolean snuff(Level level, BlockPos pos, Shadow by) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(LIGHTS)) {
            return false;
        }
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id != null && id.getPath().equals("jack_o_lantern")) {
            BlockState pumpkin = Blocks.CARVED_PUMPKIN.defaultBlockState();
            if (state.hasProperty(CarvedPumpkinBlock.FACING)) {
                pumpkin = pumpkin.setValue(CarvedPumpkinBlock.FACING, state.getValue(CarvedPumpkinBlock.FACING));
            }
            level.setBlockAndUpdate(pos, pumpkin);
            Block.popResource(level, pos, new net.minecraft.world.item.ItemStack(Blocks.TORCH));
            return true;
        }
        return level.destroyBlock(pos, true, by);
    }

    @Override
    public boolean canContinueToUse() {
        return light != null && ticks < 200 && shadow.level().getBlockState(light).is(LIGHTS) && shadow.getTarget() == null;
    }

    @Override
    public void start() {
        ticks = 0;
    }

    @Override
    public void stop() {
        light = null;
        shadow.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        if (light == null) {
            return;
        }
        shadow.getLookControl().setLookAt(light.getX() + 0.5, light.getY() + 0.5, light.getZ() + 0.5);
        if (shadow.distanceToSqr(light.getX() + 0.5, light.getY() - 0.5, light.getZ() + 0.5) <= 6.25) {
            snuff(shadow.level(), light, shadow);
            light = null;
        } else if (ticks % 10 == 1) {
            shadow.getNavigation().moveTo(light.getX() + 0.5, light.getY(), light.getZ() + 0.5, 1.0D);
        }
    }
}
