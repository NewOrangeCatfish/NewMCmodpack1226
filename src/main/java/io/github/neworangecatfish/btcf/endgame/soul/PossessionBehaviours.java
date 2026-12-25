package io.github.neworangecatfish.btcf.endgame.soul;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * What a fully possessed creature does, per species (BTW CE 3.1.1, CC BY 4.0, read from the vanilla patch):
 * chicken: bursts into 3 to 5 feathers and its soul jumps on; pig: becomes a zombified piglin; villager: becomes a witch;
 * sheep: rises, falls back (no fall damage) once sheared, drops wool and dives when 16 blocks above the ground with a
 * free wolf near the ground (the "wolf bomb"); wolf: now and then starts a 200 tick possession attempt that possesses a
 * creature within 16 blocks; cow and horse: when bred, 7 in 8 births are a stillborn calf or a mutant (cave spider,
 * 10 bats, 5 silverfish or a squid). The wolf head spin and the sheep and wolf rendering are client work (not done).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class PossessionBehaviours {
    private PossessionBehaviours() {}

    public static final String BOMB_TAG = "btcf_wolf_bomb";
    public static final String ATTEMPT_TAG = "btcf_possession_attempt";
    public static final int ATTEMPT_TICKS = 200;
    public static final int ATTEMPT_CHANCE_NUM = 6;
    public static final int ATTEMPT_CHANCE_DEN = 12000;
    public static final double SHEEP_LIFT_LOW = 0.08341;
    public static final double SHEEP_LIFT_HIGH = 0.0725;
    public static final int BOMB_HEIGHT = 16;
    public static final int BOMB_WOLF_RANGE = 8;
    public static final int STILLBIRTH_DENOMINATOR = 8;

    // ------------------------------------------------------------------ level 2 reached

    static void onFullPossession(Mob m, ServerLevel level) {
        if (m instanceof Chicken c) {
            level.playSound(null, c.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.NEUTRAL, 0.6F, 1.6F);
            int feathers = level.random.nextInt(3) + 3;
            for (int i = 0; i < feathers; i++) {
                ItemEntity it = new ItemEntity(level, c.getX() + (level.random.nextDouble() - 0.5) * 2.0, c.getY() + 0.5,
                        c.getZ() + (level.random.nextDouble() - 0.5) * 2.0, new ItemStack(Items.FEATHER));
                it.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.5, 0.2 + level.random.nextDouble() * 0.3, (level.random.nextDouble() - 0.5) * 0.5);
                it.setPickUpDelay(10);
                level.addFreshEntity(it);
            }
            Possession.attemptNearby(c, Possession.SOUL_RANGE, Possession.SRC_DEATH);
            BtcfAdvancementApi.fireNear(level, c.blockPosition(), 33, "chicken_explodes", BtcfAdvancementApi.facts());
            c.discard();
        } else if (m instanceof Pig p) {
            replace(p, EntityType.ZOMBIFIED_PIGLIN, level);
        } else if (m instanceof Villager v) {
            replace(v, EntityType.WITCH, level);
        }
    }

    private static void replace(Mob old, EntityType<? extends Mob> type, ServerLevel level) {
        Mob n = type.create(level);
        if (n == null) return;
        n.moveTo(old.getX(), old.getY(), old.getZ(), old.getYRot(), old.getXRot());
        n.setPersistenceRequired();
        if (old.hasCustomName()) n.setCustomName(old.getCustomName());
        old.discard();
        level.addFreshEntity(n);
        level.playSound(null, n.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.NEUTRAL, 1.5F, 0.4F);
    }

    // ------------------------------------------------------------------ every tick while fully possessed

    static void tickFull(Mob m, ServerLevel level) {
        if (m instanceof Sheep s) sheep(s, level);
        else if (m instanceof Wolf w) wolf(w, level);
    }

    private static void sheep(Sheep s, ServerLevel level) {
        if (s.isSheared() || s.isInWater() || s.isInLava()) return;
        Vec3 d = s.getDeltaMovement();
        double lift = s.getY() < 125 ? SHEEP_LIFT_LOW : SHEEP_LIFT_HIGH;
        double dy = d.y + lift;
        if (!s.onGround() && level.dimension() == Level.OVERWORLD && s.getY() > 100 && !checkWolfBomb(s, level) && d.y > -0.012F) dy -= 0.005;
        s.setDeltaMovement(d.x, dy, d.z);
        s.hasImpulse = true;
        s.fallDistance = 0;
    }

    /** BTW checkForWolfBomb, once a second: 16 blocks above solid ground with a free wolf within 8 blocks of the ground below. */
    static boolean checkWolfBomb(Sheep s, ServerLevel level) {
        if (level.getGameTime() % 20 != 0) return false;
        int x = s.getBlockX(), z = s.getBlockZ();
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
        if (s.getBlockY() - top < BOMB_HEIGHT) return false;
        if (!level.getBlockState(new BlockPos(x, top, z)).getFluidState().isEmpty()) return false;
        AABB box = new AABB(x - BOMB_WOLF_RANGE, top - BOMB_WOLF_RANGE, z - BOMB_WOLF_RANGE, x + 1 + BOMB_WOLF_RANGE, top + 1 + BOMB_WOLF_RANGE, z + 1 + BOMB_WOLF_RANGE);
        if (level.getEntitiesOfClass(Wolf.class, box, w -> w.isAlive() && !Possession.isPossessed(w)).isEmpty()) return false;
        initiateWolfBomb(s, level);
        return true;
    }

    /** Shears the sheep for free, so the lift stops and it falls (fall damage applies again). */
    public static void initiateWolfBomb(Sheep s, ServerLevel level) {
        s.setSheared(true);
        s.getPersistentData().putBoolean(BOMB_TAG, true);
        int count = 1 + level.random.nextInt(3);
        Item wool = woolItem(s);
        for (int i = 0; i < count; i++) {
            ItemEntity it = new ItemEntity(level, s.getX(), s.getY() + 1.0, s.getZ(), new ItemStack(wool));
            it.setDeltaMovement((level.random.nextFloat() - level.random.nextFloat()) * 0.1, level.random.nextFloat() * 0.05 + 0.2, (level.random.nextFloat() - level.random.nextFloat()) * 0.1);
            level.addFreshEntity(it);
        }
        level.playSound(null, s.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.NEUTRAL, 1.0F, 0.6F);
    }

    private static Item woolItem(Sheep s) {
        Item btw = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "wool"));
        if (btw != null && btw != Items.AIR) return btw;
        Item v = ForgeRegistries.ITEMS.getValue(new ResourceLocation(s.getColor().getName() + "_wool"));
        return v == null || v == Items.AIR ? Items.WHITE_WOOL : v;
    }

    private static void wolf(Wolf w, ServerLevel level) {
        var tag = w.getPersistentData();
        int countdown = tag.getInt(ATTEMPT_TAG);
        if (countdown > 0) {
            if (countdown == ATTEMPT_TICKS) {
                io.github.neworangecatfish.btcf.endgame.net.EndgameNetwork.headSpin(w);
                level.playSound(null, w.blockPosition(), SoundEvents.PORTAL_AMBIENT, SoundSource.NEUTRAL, 3.0F, level.random.nextFloat() * 0.1F + 0.75F);
            }
            countdown--;
            tag.putInt(ATTEMPT_TAG, countdown);
            if (countdown <= 0) Possession.attemptNearby(w, Possession.SOUL_RANGE, Possession.SRC_WOLF);
        } else if (level.random.nextInt(ATTEMPT_CHANCE_DEN) < ATTEMPT_CHANCE_NUM) {
            tag.putInt(ATTEMPT_TAG, ATTEMPT_TICKS);
        }
    }

    public static boolean isEngagedInAttempt(Wolf w) {
        return w.getPersistentData().getInt(ATTEMPT_TAG) > 0;
    }

    // ------------------------------------------------------------------ fall damage, dive bomb

    /** A fully possessed sheep that was not sheared takes no fall damage; a bombing sheep that dies of the fall is a dive bomb. */
    @SubscribeEvent
    public static void fall(LivingFallEvent e) {
        if (e.getEntity() instanceof Sheep s && Possession.isFullyPossessed(s) && !s.isSheared()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof Sheep s && s.getPersistentData().getBoolean(BOMB_TAG) && e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL)
                && s.level() instanceof ServerLevel level) {
            BtcfAdvancementApi.fireNear(level, s.blockPosition(), 128, "sheep_dive_bomb", BtcfAdvancementApi.facts());
        }
    }

    // ------------------------------------------------------------------ births

    /** Cow and horse births when either parent is fully possessed (BTW giveBirthAtTargetLocation). */
    @SubscribeEvent
    public static void birth(BabyEntitySpawnEvent e) {
        Mob a = e.getParentA();
        Mob b = e.getParentB();
        if (!(a.level() instanceof ServerLevel level) || !(a instanceof Cow || a instanceof AbstractHorse)) return;
        if (!(Possession.isFullyPossessed(a) || Possession.isFullyPossessed(b))) return;
        if (level.random.nextInt(STILLBIRTH_DENOMINATOR) == 0) return;
        e.setCanceled(true);
        boolean end = level.dimension() == Level.END;
        boolean cow = a instanceof Cow;
        boolean mutant = !end && (!cow || level.random.nextInt(2) == 0);
        if (mutant) {
            Mob last = birthMutant(level, a);
            if (cow) BtcfAdvancementApi.fireNear(level, a.blockPosition(), 33, "cow_mutant_birth", BtcfAdvancementApi.facts());
        } else {
            stillBirth(level, a, b);
        }
    }

    /** 1 in 20 cave spider, 3 in 20 ten bats, 3 in 20 five silverfish, otherwise a squid. */
    public static Mob birthMutant(ServerLevel level, Mob at) {
        int roll = level.random.nextInt(20);
        EntityType<? extends Mob> type;
        int count = 1;
        if (roll == 0) type = EntityType.CAVE_SPIDER;
        else if (roll < 4) { type = EntityType.BAT; count = 10; }
        else if (roll < 7) { type = EntityType.SILVERFISH; count = 5; }
        else type = EntityType.SQUID;
        Mob last = null;
        for (int i = 0; i < count; i++) {
            Mob child = type.create(level);
            if (child == null) continue;
            child.moveTo(at.getX(), at.getY(), at.getZ(), level.random.nextFloat() * 360F, 0);
            level.addFreshEntity(child);
            last = child;
        }
        return last;
    }

    private static void stillBirth(ServerLevel level, Mob a, Mob b) {
        if (!(a instanceof net.minecraft.world.entity.animal.Animal an) || !(b instanceof net.minecraft.world.entity.animal.Animal bn)) return;
        var baby = an.getBreedOffspring(level, bn);
        if (baby == null) return;
        baby.setBaby(true);
        baby.moveTo(a.getX(), a.getY(), a.getZ(), 0, 0);
        level.addFreshEntity(baby);
        baby.hurt(level.damageSources().generic(), 20.0F);
    }
}
