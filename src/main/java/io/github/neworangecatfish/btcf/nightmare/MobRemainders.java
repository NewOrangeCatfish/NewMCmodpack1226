package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.MushWorm;
import io.github.neworangecatfish.btcf.mob.NightmareCreeper;
import io.github.neworangecatfish.btcf.mob.RadioactiveEnderman;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Smaller Nightmare Mode mob rules (1.1.6 by elmi2305, MIT; new code): the calm Enderman's aura (nm056), the Mush Worm's pollen
 * cloud (nm043), the blaze's notice range (nm008), eclipsed creepers that survive their blast and charged creepers' drops
 * (nm050), and the Wither's blink and block breaking (nm059).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class MobRemainders {
    private MobRemainders() {}

    public static final double AURA_RANGE = 7.0;
    public static final int SECOND_FUSE = 20;
    public static final double BLAZE_FOLLOW_RANGE = 30.0;

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide() && !e.loadedFromDisk() && e.getEntity() instanceof Blaze blaze && NightmareState.enabled()) {
            AttributeInstance range = blaze.getAttribute(Attributes.FOLLOW_RANGE);
            if (range != null) {
                range.setBaseValue(BLAZE_FOLLOW_RANGE);
            }
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        LivingEntity living = e.getEntity();
        if (living.level().isClientSide() || !NightmareState.enabled()) {
            return;
        }
        if (living instanceof EnderMan enderman && living.tickCount % 10 == 0) {
            aura(enderman);
        } else if (living instanceof WitherBoss wither && !(living instanceof BloodWither) && !(living instanceof io.github.neworangecatfish.btcf.underworld.mob.AwakenedWither) && !wither.isNoAi()
                && wither.getInvulnerableTicks() <= 0) {
            witherBreaks(wither);
        }
    }

    /**
     * Standing within 7 blocks of an Enderman that has no target gives slowness, weakness, mining fatigue and blindness for 3
     * seconds (a radioactive one poisons instead); not in the End.
     */
    public static void aura(EnderMan enderman) {
        if (enderman.getTarget() != null || enderman.level().dimension() == Level.END) {
            return;
        }
        Player p = enderman.level().getNearestPlayer(enderman.getX(), enderman.getY(), enderman.getZ(), AURA_RANGE, true);
        if (p != null && !p.isCreative()) {
            auraOn(enderman, p);
        }
    }

    /** What the aura does to one player. */
    public static void auraOn(EnderMan enderman, Player p) {
        if (enderman instanceof RadioactiveEnderman) {
            if (!p.hasEffect(MobEffects.POISON)) {
                p.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), enderman);
            }
            return;
        }
        for (var effect : new net.minecraft.world.effect.MobEffect[] {MobEffects.MOVEMENT_SLOWDOWN, MobEffects.WEAKNESS,
                MobEffects.DIG_SLOWDOWN, MobEffects.BLINDNESS}) {
            p.addEffect(new MobEffectInstance(effect, 60, 0), enderman);
        }
    }

    /** A dead Mush Worm leaves a cloud of pollen, 2 to 3 blocks wide, that poisons (II, 4 seconds) for 10 seconds. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof MushWorm worm && !worm.level().isClientSide() && NightmareState.enabled()) {
            AreaEffectCloud cloud = new AreaEffectCloud(worm.level(), worm.getX(), worm.getY() + 0.6, worm.getZ());
            cloud.setRadius(2.0F + worm.getRandom().nextFloat());
            cloud.setRadiusPerTick(0.0F);
            cloud.setRadiusOnUse(0.0F);
            cloud.setDuration(200);
            cloud.setWaitTime(0);
            cloud.setParticle(ParticleTypes.HAPPY_VILLAGER);
            cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
            worm.level().addFreshEntity(cloud);
        }
    }

    /**
     * True when this creeper lives through its own blast: an eclipsed plain creeper with a target. It is pushed away from the
     * target and hops; the caller restarts its fuse.
     */
    public static boolean survivesBlast(Creeper creeper) {
        LivingEntity target = creeper.getTarget();
        if (!NightmareState.enabled() || creeper instanceof NightmareCreeper || target == null
                || !NightmareMobs.isEclipsed(creeper)) {
            return false;
        }
        double dx = creeper.getX() - target.getX();
        double dz = creeper.getZ() - target.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        double up = creeper.getY() - 2.5 < target.getY() ? 0.5 : creeper.getDeltaMovement().y;
        creeper.setDeltaMovement(len < 1.0E-4 ? 0.0 : dx / len * 0.2, up, len < 1.0E-4 ? 0.0 : dz / len * 0.2);
        creeper.hurtMarked = true;
        return true;
    }

    /** A charged creeper drops a ghast tear, and one time in three creeper oysters as well. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (e.getEntity() instanceof Creeper creeper && !creeper.level().isClientSide() && NightmareState.enabled()
                && creeper.isPowered()) {
            drop(e, new ItemStack(Items.GHAST_TEAR));
            if (creeper.getRandom().nextInt(3) == 0) {
                drop(e, new ItemStack(BtcfItems.get("creeper_oysters")));
            }
        }
    }

    private static void drop(LivingDropsEvent e, ItemStack stack) {
        LivingEntity dead = e.getEntity();
        e.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY(), dead.getZ(), stack));
    }

    /** The Wither blinks after one shot in ten; once it has revived, the landing also explodes. */
    public static void afterWitherShot(WitherBoss wither) {
        if (!wither.level().isClientSide() && NightmareState.enabled() && !(wither instanceof BloodWither)
                && !(wither instanceof io.github.neworangecatfish.btcf.underworld.mob.AwakenedWither)
                && wither.getRandom().nextInt(10) == 0) {
            witherBlink(wither);
        }
    }

    public static void witherBlink(WitherBoss wither) {
        var r = wither.getRandom();
        int x = net.minecraft.util.Mth.floor(wither.getX()) + (r.nextBoolean() ? -1 : 1) * (r.nextInt(5) + 3);
        int z = net.minecraft.util.Mth.floor(wither.getZ()) + (r.nextBoolean() ? -1 : 1) * (r.nextInt(5) + 3);
        int y = net.minecraft.util.Mth.floor(wither.getY()) + r.nextInt(4) - 2;
        wither.teleportTo(x, y, z);
        if (WitherEvents.revived(wither)) {
            boolean grief = ForgeEventFactory.getMobGriefingEvent(wither.level(), wither);
            wither.level().explode(wither, x, wither.getEyeY(), z, 5.0F + r.nextFloat() * 2.0F, true,
                    grief ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
        }
        wither.level().playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.0F, 1.0F);
    }

    /** Blocks no Wither of Nightmare Mode breaks: the unbreakable ones and obsidian. */
    public static boolean witherMayBreak(BlockState state, Level level, BlockPos pos) {
        return !state.isAir() && state.getFluidState().isEmpty() && !state.is(BlockTags.WITHER_IMMUNE) && !state.is(Blocks.OBSIDIAN)
                && !state.is(Blocks.CRYING_OBSIDIAN) && state.getDestroySpeed(level, pos) >= 0;
    }

    /**
     * The Wither clears whatever its body touches, every tick, and every fourth tick the 2 by 2 column 3 to 5 blocks up while its
     * target is less than 4 blocks below it.
     */
    public static void witherBreaks(WitherBoss wither) {
        Level level = wither.level();
        if (!ForgeEventFactory.getMobGriefingEvent(level, wither)) {
            return;
        }
        AABB box = wither.getBoundingBox().inflate(0.5, 0.0, 0.5);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            if (witherMayBreak(level.getBlockState(pos), level, pos)) {
                level.destroyBlock(pos.immutable(), false, wither);
            }
        }
        LivingEntity target = wither.getTarget();
        if (target == null || wither.tickCount % 4 != 0 || wither.getY() - target.getY() >= 4.0) {
            return;
        }
        BlockPos base = wither.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-1, 3, -1), base.offset(0, 5, 0))) {
            if (witherMayBreak(level.getBlockState(pos), level, pos)) {
                level.destroyBlock(pos.immutable(), true, wither);
            }
        }
    }
}
