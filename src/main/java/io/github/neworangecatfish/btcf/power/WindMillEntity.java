package io.github.neworangecatfish.btcf.power;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Wind mill: a 13 x 13 disk on a horizontal axle. Gives power while it turns; overpowers its axle line in a thunderstorm. */
public class WindMillEntity extends MillEntity {
    public static final int RADIUS = 6;

    public WindMillEntity(EntityType<? extends WindMillEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public int bladeCount() {
        return 4;
    }

    @Override
    protected Item dropItem() {
        return PowerRegistry.WINDMILL.get();
    }

    @Override
    protected float[] boxSize() {
        return new float[] {12.8f, 12.8f, 0.8f};
    }

    public static boolean canStandAt(ServerLevel level, BlockPos c, Direction.Axis axis) {
        BlockState s = level.getBlockState(c);
        return s.getBlock() instanceof AxleBlock && s.getValue(AxleBlock.AXIS) == axis && axis != Direction.Axis.Y
                && diskFree(level, c, axis, RADIUS, false);
    }

    @Override
    protected boolean structureValid(ServerLevel level, BlockPos c) {
        return canStandAt(level, c, getMillAxis());
    }

    @Override
    protected float computeSpeed(ServerLevel level, BlockPos c) {
        if (!skyOpen(level, c)) return 0f;
        float mag = PowerRules.windSpeed(false, PowerWalk.dimensionKind(level), stormOn(level, c.above()));
        return -mag;
    }

    @Override
    protected boolean stormOverpowers(ServerLevel level, BlockPos c) {
        return stormOn(level, c.above());
    }

    @Override
    protected void applyPower(ServerLevel level, BlockPos c, boolean give) {
        MillAxles.swap(level, c, getMillAxis(), give);
        if (!give) PowerWalk.recheckGearBoxesAlong(level, c);
    }

    @Override
    protected void overpower(ServerLevel level, BlockPos c) {
        PowerWalk.overpowerAlong(level, c);
    }
}
