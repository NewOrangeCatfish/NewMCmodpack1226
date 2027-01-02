package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mite.MiteMob;
import io.github.neworangecatfish.btcf.mob.SpiderWebProjectile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What Nightmare Mode's slimes do besides hopping (ideas and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code):
 * a slime of size 2 or more with a player within 16 blocks spits a web at them every 70 to 110 ticks (the first after 50),
 * a magma cube throws a small fireball at whatever hurt it instead, and a jumping magma cube may shed a half-size one.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareSlimes {
    private static final String TIMER = "btcf_nm_slime_shot";
    private static final String SPLITS = "btcf_nm_cube_splits";
    private static final String STREAK = "btcf_nm_cube_streak";
    public static final int SHOT_AT = 110;
    public static final int SHOT_START = 60;
    public static final int SHOT_REST = 40;
    public static final double SHOT_RANGE = 16.0;
    public static final int CUBE_MAX_SPLITS = 5;

    private NightmareSlimes() {}

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Slime slime) || slime instanceof MiteMob || !(slime.level() instanceof ServerLevel level)
                || !NightmareState.enabled() || !slime.isAlive() || slime.isPassenger() || slime.getSize() < 2 || slime.isNoAi()) {
            return;
        }
        Player near = level.getNearestPlayer(slime.getX(), slime.getY(), slime.getZ(), SHOT_RANGE, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
        if (near != null) {
            step(level, slime, near);
        }
    }

    /** One tick with a player in range; true when the slime's timer ran out (it then shot if it had something to shoot at). */
    public static boolean step(ServerLevel level, Slime slime, Player near) {
        var data = slime.getPersistentData();
        int t = (data.contains(TIMER) ? data.getInt(TIMER) : SHOT_START) + 1;
        if (t < SHOT_AT) {
            data.putInt(TIMER, t);
            return false;
        }
        data.putInt(TIMER, slime.getRandom().nextInt(SHOT_REST));
        if (!(slime instanceof MagmaCube)) {
            level.addFreshEntity(SpiderWebProjectile.spit(slime, near));
            return true;
        }
        LivingEntity foe = slime.getLastHurtByMob();
        if (foe != null && foe.isAlive()) {
            SmallFireball ball = new SmallFireball(level, slime, foe.getX() - slime.getX(), foe.getY(0.5D) - slime.getY(0.5D),
                    foe.getZ() - slime.getZ());
            ball.setPos(ball.getX(), slime.getY(0.5D) + 0.5D, ball.getZ());
            level.levelEvent(null, LevelEvent.SOUND_BLAZE_FIREBALL, slime.blockPosition(), 0);
            level.addFreshEntity(ball);
        }
        return true;
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent e) {
        if (e.getEntity() instanceof MagmaCube cube && !(cube instanceof MiteMob) && cube.level() instanceof ServerLevel level
                && NightmareState.enabled()) {
            splitCube(level, cube, cube.getRandom().nextFloat());
        }
    }

    /** A cube of size 2 or more sheds a half-size one: 30% at first (60% on a Hell night), less after every split, five at most. */
    public static boolean splitCube(ServerLevel level, MagmaCube cube, float roll) {
        var data = cube.getPersistentData();
        int splits = data.getInt(SPLITS);
        float streak = data.contains(STREAK) ? data.getFloat(STREAK) : 1.0F;
        int size = cube.getSize();
        if (size < 2 || splits >= CUBE_MAX_SPLITS || roll >= 0.3F / streak * (NightmareState.hell() ? 2 : 1)) {
            return false;
        }
        MagmaCube child = EntityType.MAGMA_CUBE.create(level);
        if (child == null) {
            return false;
        }
        child.setSize(size / 2, true);
        child.moveTo(cube.getX(), cube.getY(), cube.getZ(), cube.getYRot(), 0.0F);
        level.addFreshEntity(child);
        data.putFloat(STREAK, streak + 2 + size);
        data.putInt(SPLITS, splits + 1);
        return true;
    }
}
