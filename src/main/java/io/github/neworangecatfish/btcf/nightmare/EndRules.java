package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.endgame.SoulforgedArmor;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.ShadowZombie;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Nightmare Mode rules for the End (ideas from Nightmare Mode by elmi2305, MIT, read as the specification): creepers spawn in the End
 * and take no fall damage, so do skeletons, every Enderman hunts a player who wears no Ender Spectacles, and when the dragon dies every
 * Enderman nearby turns into a Shadow Zombie. The dragon fight itself, crystals and the boss bar belong to the End fight.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class EndRules {
    private EndRules() {}

    /**
     * Replaces every Enderman in the dragon death box around {@code center} by a Shadow Zombie. Returns how many were replaced.
     * The new zombie is an ordinary monster, as in the add-on: it counts toward the monster cap and can despawn. Marked
     * persistent it would not count, the End would fill up with a second cap's worth of monsters, and they would stay forever.
     */
    public static int convertEndermen(ServerLevel level, Vec3 center) {
        int[] box = NightmareRules.DRAGON_DEATH_BOX;
        AABB area = AABB.ofSize(center, box[0], box[1], box[2]);
        List<EnderMan> men = level.getEntitiesOfClass(EnderMan.class, area);
        int n = 0;
        for (EnderMan man : men) {
            ShadowZombie sz = BtcfMobs.SHADOW_ZOMBIE.get().create(level);
            if (sz == null) {
                continue;
            }
            sz.moveTo(man.getX(), man.getY(), man.getZ(), man.getYRot(), 0.0F);
            sz.getAttribute(Attributes.MAX_HEALTH).setBaseValue(NightmareRules.dragonDeathShadowHealth(man.getRandom().nextInt(10)));
            sz.setHealth(sz.getMaxHealth());
            man.discard();
            level.addFreshEntity(sz);
            n++;
        }
        return n;
    }

    /** One Shadow Zombie in this many that spawns in the End carries an End crystal (inferred: the add-on's "crystalhead" numbers are not known). */
    public static final int CRYSTAL_HEAD_ODDS = 6;

    public static boolean endermenGone(net.minecraft.server.MinecraftServer server) {
        var m = io.github.neworangecatfish.btcf.endfight.EndFightData.get(server).machine();
        return NightmareRules.endermenGone(NightmareState.enabled(), m.killedMask(), m.phase(),
                io.github.neworangecatfish.btcf.spawn.WorldProgressData.get(server).dragonDefeated);
    }

    /** Puts an End crystal on a zombie's head (it rides it). Returns the crystal, or null when it could not be added. */
    public static net.minecraft.world.entity.boss.enderdragon.EndCrystal mountCrystal(ServerLevel level, net.minecraft.world.entity.Mob zombie) {
        var crystal = EntityType.END_CRYSTAL.create(level);
        if (crystal == null) {
            return null;
        }
        crystal.moveTo(zombie.getX(), zombie.getY() + zombie.getBbHeight(), zombie.getZ(), 0, 0);
        crystal.setShowBottom(false);
        if (!level.addFreshEntity(crystal)) {
            return null;
        }
        if (!crystal.startRiding(zombie, true)) {
            crystal.discard();
            return null;
        }
        ZombieVariants.trackCrystal(crystal);
        return crystal;
    }

    /** Shadow Zombies that appear in the End sometimes wear a crystal, which heals dragons near it and blows up near a player. */
    @SubscribeEvent
    public static void crystalHeadJoin(EntityJoinLevelEvent e) {
        if (!(e.getEntity() instanceof ShadowZombie z) || e.getLevel().isClientSide || e.loadedFromDisk()
                || e.getLevel().dimension() != Level.END || !NightmareState.enabled() || !(e.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (level.random.nextInt(CRYSTAL_HEAD_ODDS) == 0) {
            level.getServer().execute(() -> { // the zombie is not in the level yet while its join event runs
                if (z.isAlive() && z.level() == level && z.getPassengers().isEmpty()) {
                    mountCrystal(level, z);
                }
            });
        }
    }

    /** The crystal does not outlive its zombie. */
    @SubscribeEvent
    public static void crystalHeadDies(LivingDeathEvent e) {
        if (e.getEntity() instanceof net.minecraft.world.entity.monster.Zombie z && !z.level().isClientSide) {
            for (net.minecraft.world.entity.Entity p : List.copyOf(z.getPassengers())) {
                if (p instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal) {
                    p.discard();
                }
            }
        }
    }

    /** Natural Enderman spawns stop in the End once {@link #endermenGone}. */
    @SubscribeEvent
    public static void endermanGate(MobSpawnEvent.PositionCheck e) {
        if (e.getEntity().getType() == EntityType.ENDERMAN && e.getLevel().getLevel().dimension() == Level.END
                && (e.getSpawnType() == MobSpawnType.NATURAL || e.getSpawnType() == MobSpawnType.CHUNK_GENERATION)
                && e.getLevel().getLevel().getServer() != null && endermenGone(e.getLevel().getLevel().getServer())) {
            e.setResult(Event.Result.DENY);
        }
    }

    /** True while an Enderman in the End is allowed to hunt this player on sight (no Ender Spectacles on the head). */
    public static boolean huntsPlayer(Player p) {
        return !SoulforgedArmor.wearingEnderSpectacles(p) && !p.isSpectator();
    }

    @SubscribeEvent
    public static void dragonDies(LivingDeathEvent e) {
        if (e.getEntity() instanceof EnderDragon dragon && dragon.level() instanceof ServerLevel level && NightmareState.enabled()) {
            convertEndermen(level, dragon.position());
        }
    }

    @SubscribeEvent
    public static void endermanJoin(EntityJoinLevelEvent e) {
        if (e.getEntity() instanceof EnderMan man && !e.getLevel().isClientSide && e.getLevel().dimension() == Level.END && NightmareState.enabled()) {
            man.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(man, Player.class, 10, true, false, t -> t instanceof Player p && huntsPlayer(p)));
        }
    }

    @SubscribeEvent
    public static void noFallDamage(LivingFallEvent e) {
        if ((e.getEntity() instanceof Creeper || e.getEntity() instanceof AbstractSkeleton)
                && e.getEntity().level().dimension() == Level.END && NightmareState.enabled()) {
            e.setCanceled(true);
        }
    }

    /** Zombified piglins spawn in the overworld only on the night of the Hell event (the biome modifier zombified_piglin_hell adds them). */
    @SubscribeEvent
    public static void hellPiglinGate(MobSpawnEvent.PositionCheck e) {
        if (e.getEntity().getType() == EntityType.ZOMBIFIED_PIGLIN && e.getLevel().getLevel().dimension() == Level.OVERWORLD
                && (e.getSpawnType() == MobSpawnType.NATURAL || e.getSpawnType() == MobSpawnType.CHUNK_GENERATION)
                && !(NightmareState.enabled() && NightmareState.hell())) {
            e.setResult(Event.Result.DENY);
        }
    }

    /**
     * The Blood Moon Skeleton entry (biome modifier blood_moon_skeleton_nether) adds skeletons to every Nether biome. They may spawn
     * there only on a Blood Moon with Nightmare Mode on, or inside a structure such as a fortress where vanilla already allows them.
     */
    @SubscribeEvent
    public static void bloodMoonSkeletonGate(MobSpawnEvent.PositionCheck e) {
        if (e.getEntity().getType() == EntityType.SKELETON && e.getLevel().getLevel().dimension() == Level.NETHER
                && (e.getSpawnType() == MobSpawnType.NATURAL || e.getSpawnType() == MobSpawnType.CHUNK_GENERATION)
                && !(NightmareState.enabled() && NightmareState.bloodMoon())
                && !e.getLevel().getLevel().structureManager().hasAnyStructureAt(net.minecraft.core.BlockPos.containing(e.getX(), e.getY(), e.getZ()))) {
            e.setResult(Event.Result.DENY);
        }
    }

    /** The End creeper spawn entry comes from a biome modifier; it only works while Nightmare Mode is on. */
    @SubscribeEvent
    public static void creeperGate(MobSpawnEvent.PositionCheck e) {
        if (e.getEntity().getType() == EntityType.CREEPER && e.getLevel().getLevel().dimension() == Level.END
                && (e.getSpawnType() == MobSpawnType.NATURAL || e.getSpawnType() == MobSpawnType.CHUNK_GENERATION) && !NightmareState.enabled()) {
            e.setResult(Event.Result.DENY);
        }
    }
}
