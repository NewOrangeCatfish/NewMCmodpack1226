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

    private static final EntityDataAccessor<Integer> BLADES = SynchedEntityData.defineId(WindMillEntity.class, EntityDataSerializers.INT);
    private int nextBlade;

    public WindMillEntity(EntityType<? extends WindMillEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(BLADES, 0);
    }

    /** Wool colour id 0 to 15 (0 = white, undyed) of one of the 4 blades. */
    public int getBladeColor(int blade) {
        return (entityData.get(BLADES) >> (4 * blade)) & 15;
    }

    public void setBladeColor(int blade, int color) {
        int v = entityData.get(BLADES);
        v = (v & ~(15 << (4 * blade))) | ((color & 15) << (4 * blade));
        entityData.set(BLADES, v);
    }

    /** Dye or dung (brown) colours the blades one per right click, in turn (BTW rule). */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        int color = -1;
        if (held.getItem() instanceof DyeItem dye) color = dye.getDyeColor().getId();
        else if (!held.isEmpty() && ForgeRegistries.ITEMS.getKey(held.getItem()).equals(new ResourceLocation(BtcfInfo.MOD_ID, "dung"))) color = DyeColor.BROWN.getId();
        if (color < 0) return InteractionResult.PASS;
        if (!level().isClientSide) {
            setBladeColor(nextBlade, color);
            nextBlade = (nextBlade + 1) % 4;
            if (!player.getAbilities().instabuild) held.shrink(1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Blades", entityData.get(BLADES));
        tag.putInt("NextBlade", nextBlade);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(BLADES, tag.getInt("Blades"));
        nextBlade = tag.getInt("NextBlade");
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
