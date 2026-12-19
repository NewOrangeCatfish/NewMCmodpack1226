package io.github.neworangecatfish.btcf.farm;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;

/**
 * BTW gourd rules (new code from the ideas of GourdBlock): a pumpkin falls like sand, hurts things it lands on, and
 * bursts into its drops when it lands after a long fall, chance (fall - 5) in 10, never into water. A fast arrow bursts it too.
 */
public class GourdBlock extends FallingBlock {
    /** Arrows burst a gourd at or above this squared speed (blocks per tick). */
    public static final double ARROW_SPEED_SQUARED_TO_EXPLODE = 1.1;
    private final Supplier<Item> burstItem;
    private final int burstCount;
    private final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> damageType;

    /** BTW damage sources fcPumpkin ("took wearing a pumpkin a bit too far") and fcMelon ("was smothered in melons"). */
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> PUMPKIN_DAMAGE = damageKey("pumpkin");
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> MELON_DAMAGE = damageKey("melon");

    private static net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> damageKey(String path) {
        return net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,
                new net.minecraft.resources.ResourceLocation(io.github.neworangecatfish.btcf.BtcfInfo.MOD_ID, path));
    }

    public GourdBlock(Properties props, Supplier<Item> burstItem, int burstCount) {
        super(props);
        this.burstItem = burstItem;
        this.burstCount = burstCount;
        this.damageType = PUMPKIN_DAMAGE;
    }

    /** Chance out of 10 that a gourd bursts after falling this far (pure rule, JUnit tested). */
    public static int burstChanceTenths(float fallDistance) {
        return GourdRules.burstChanceTenths(fallDistance);
    }

    @Override
    public void onLand(Level level, BlockPos pos, BlockState state, BlockState replaced, FallingBlockEntity entity) {
        if (level.isClientSide) return;
        boolean water = replaced.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
        landed(level, pos, entity.fallDistance, damageType, burstItem.get(), burstCount, water);
    }

    /**
     * The landing rule shared by gourds and the vanilla melon: things under the block take 1 damage after a fall over 1 block,
     * and the block bursts into {@code count} of the item with chance floor(fall - 5) in 10, never into water.
     */
    public static void landed(Level level, BlockPos pos, float fall,
            net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> damageType, Item item, int count, boolean water) {
        if (level.isClientSide) return;
        crush(level, pos, fall, damageType);
        water = water || level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER);
        if (!water && level.random.nextInt(10) < burstChanceTenths(fall)) {
            burst(level, pos, item, count);
        } else {
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
    }

    /** A gourd that fell more than a block hurts (1) every living thing in the cell it lands in, with its own death message. */
    public static void crush(Level level, BlockPos pos, float fallDistance,
            net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> type) {
        if ((int) Math.floor(fallDistance - 1.0F) <= 0) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos))) {
            e.hurt(io.github.neworangecatfish.btcf.groth.GrothDamage.source(level, type), 1.0F);
        }
    }

    /** Removes the block and throws its drops. */
    public void burst(Level level, BlockPos pos) {
        burst(level, pos, burstItem.get(), burstCount);
    }

    /** Bursts whatever block is at the position into {@code count} of the item (also used for vanilla melons). */
    public static void burst(Level level, BlockPos pos, Item item, int count) {
        BlockState state = level.getBlockState(pos);
        level.removeBlock(pos, false);
        if (level.isClientSide) return;
        for (int i = 0; i < count; i++) {
            net.minecraft.world.entity.item.ItemEntity ie = new net.minecraft.world.entity.item.ItemEntity(level,
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, new ItemStack(item));
            ie.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.5, 0.2 + level.random.nextDouble() * 0.3,
                    (level.random.nextDouble() - 0.5) * 0.5);
            ie.setPickUpDelay(10);
            level.addFreshEntity(ie);
        }
        level.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F);
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5,
                    pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.1);
        }
    }
}
