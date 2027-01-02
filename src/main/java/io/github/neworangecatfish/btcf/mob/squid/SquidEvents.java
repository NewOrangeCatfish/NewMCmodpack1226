package io.github.neworangecatfish.btcf.mob.squid;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.MobRules;
import java.util.Map;
import java.util.WeakHashMap;
import io.github.neworangecatfish.btcf.underworld.mob.VoidSquid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW squid behaviour on the vanilla squid, from BTWSquidEntity (BTW CE 3.1.1, CC BY 4.0):
 * aggression in the dark, the tentacle attack (range 6, 100 tick cooldown, 20 ticks, flings what it hits), head crabbing on
 * players, animals, villagers, wolves and zombies, and possession (persistent, fall-proof, leaps, may turn into a ghast). Server side only: the vanilla squid model has no
 * tentacle arm, so the attack is seen as bubbles, sound and the target being flung. Needs a playtest.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SquidEvents {
    private SquidEvents() {}

    private static final Map<Squid, SquidState> STATES = new WeakHashMap<>();

    public static SquidState state(Squid squid) {
        synchronized (STATES) {
            return STATES.get(squid);
        }
    }

    private static SquidState stateOrCreate(Squid squid) {
        synchronized (STATES) {
            return STATES.computeIfAbsent(squid, s -> new SquidState());
        }
    }

    /** How many squids have a state right now (tests). */
    public static int stateCount() {
        synchronized (STATES) {
            return STATES.size();
        }
    }

    /**
     * Drops every squid's state. A state holds the squid's target, the target holds its world, and the world holds the
     * squid, so the weak map alone would keep a closed world in memory.
     */
    public static void clear() {
        synchronized (STATES) {
            STATES.clear();
        }
    }

    /** A squid that leaves a world (died, unloaded, changed dimension) takes its state with it, for the same reason. */
    @SubscribeEvent
    public static void onLeave(net.minecraftforge.event.entity.EntityLeaveLevelEvent e) {
        if (!e.getLevel().isClientSide() && e.getEntity() instanceof Squid squid) {
            synchronized (STATES) {
                STATES.remove(squid);
            }
        }
    }

    private static boolean isBtwSquid(Entity e) {
        return e.getType() == EntityType.SQUID || e instanceof VoidSquid; // the Underworld's squid shares the hunting
    }

    public static boolean isPossessed(Squid squid) {
        return squid.getPersistentData().getBoolean(SquidState.POSSESSED_TAG);
    }

    public static boolean isHeadCrab(Squid squid) {
        return squid.getVehicle() instanceof LivingEntity;
    }

    /** Possesses a squid: it becomes persistent and starts leaping. Counted against the cap of 50 possessed squids per level. */
    public static boolean possess(Squid squid) {
        if (!(squid.level() instanceof ServerLevel level) || !squid.isAlive() || isPossessed(squid)) {
            return false;
        }
        long count = 0;
        for (Entity e : level.getAllEntities()) {
            if (e instanceof Squid s && s != squid && isPossessed(s) && s.isAlive()) {
                count++;
            }
        }
        if (count >= SquidRules.POSSESSION_CAP) {
            return false;
        }
        squid.getPersistentData().putBoolean(SquidState.POSSESSED_TAG, true);
        squid.setPersistenceRequired();
        return true;
    }

    /** Hooks the death thread's drop rule: a player with a squid on the head drops differently (PlayerDeathDrops.headCrabbedSquid). */
    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void common(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event) {
            event.enqueueWork(() -> io.github.neworangecatfish.btcf.death.PlayerDeathDrops.headCrabbedSquid =
                    p -> p.getPassengers().stream().anyMatch(e -> e instanceof Squid));
        }
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Squid squid && isBtwSquid(squid)) {
            squid.goalSelector.addGoal(5, new SquidHuntGoal(squid));
            if (squid instanceof VoidSquid voidSquid) {
                if (!event.loadedFromDisk()) {
                    voidSquid.applyStats();
                }
            } else {
                io.github.neworangecatfish.btcf.nightmare.NightmareSquids.onJoin(squid, event.loadedFromDisk());
            }
        }
    }

    /** A possessed mob that carries a head crab dies: the squid takes the soul (BTW onPossessedRidingEntityDeath). */
    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide() || !dead.getPersistentData().getBoolean(SquidState.POSSESSED_TAG)) {
            return;
        }
        for (Entity p : dead.getPassengers()) {
            if (p instanceof Squid s && isBtwSquid(s)) {
                possess(s);
            }
        }
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Squid squid) || squid.level().isClientSide() || !isBtwSquid(squid) || !squid.isAlive()) {
            return;
        }
        SquidState s = stateOrCreate(squid);
        s.tentacleCooldown -= io.github.neworangecatfish.btcf.nightmare.NightmareSquids.cooldownDrain();
        io.github.neworangecatfish.btcf.nightmare.NightmareSquids.tick(squid, s);
        updateTentacle(squid, s);
        if (s.leapCountdown > 0) {
            s.leapCountdown--;
        }
        if (isPossessed(squid)) {
            possessedTick(squid, s);
        }
        checkForHeadCrab(squid, s);
        if (isHeadCrab(squid)) {
            headCrabTick(squid, s);
        } else if (squid instanceof VoidSquid voidSquid) {
            voidHuntTick(voidSquid, s);
        } else {
            huntTick(squid, s);
        }
    }

    // ------------------------------------------------------------------ target choice

    private static void huntTick(Squid squid, SquidState s) {
        boolean night = !squid.level().isDay() || io.github.neworangecatfish.btcf.nightmare.NightmareSquids.alwaysHostile();
        boolean dark = night || squid.level().getMaxLocalRawBrightness(squid.blockPosition()) <= 1;
        double range = io.github.neworangecatfish.btcf.nightmare.NightmareSquids.aggroRange(squid, SquidRules.AGGRESSION_RANGE);
        if (s.target == null) {
            if (dark) {
                s.target = findTarget(squid, range);
            }
            if (s.target == null && SquidRules.secondarySearchTick(squid.level().getGameTime(), squid.getId())) {
                s.target = findSecondaryTarget(squid, range);
            }
        } else if (!s.target.isAlive() || squid.distanceTo(s.target) > range
                || (s.target instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            s.target = null;
        } else if (squid.getRandom().nextInt(400) == 0) {
            s.target = findTarget(squid, range);
        }
        LivingEntity t = s.target;
        if (t != null && squid.isInWater() && (!t.isInWater() || t.isPassenger() || io.github.neworangecatfish.btcf.nightmare.NightmareSquids.attacksSwimmers())
                && s.tentacleTick < 0 && s.tentacleCooldown <= 0
                && squid.getRandom().nextInt(20) == 0) {
            attemptTentacle(squid, s, t);
        }
    }

    /** The Void Squid wants players and nothing else, lit or not, and strikes whenever it can. */
    private static void voidHuntTick(VoidSquid squid, SquidState s) {
        if (s.target == null) {
            s.target = nearestPrey(squid, squid.range());
        } else if (!VoidSquid.prey(s.target) || squid.distanceTo(s.target) > VoidSquid.LOSE_RANGE) {
            s.target = null;
        } else if (squid.getRandom().nextInt(400) == 0) {
            s.target = nearestPrey(squid, squid.range());
        }
        if (s.target != null && s.tentacleTick < 0 && s.tentacleCooldown <= 0 && squid.getRandom().nextInt(20) == 0) {
            attemptTentacle(squid, s, s.target);
        }
    }

    private static LivingEntity nearestPrey(VoidSquid squid, double range) {
        Player best = null;
        double bestD = range * range;
        for (Player p : squid.level().players()) {
            double d = p.distanceToSqr(squid);
            if (d < bestD && VoidSquid.prey(p) && !p.isPassenger()) {
                best = p;
                bestD = d;
            }
        }
        return best;
    }

    private static LivingEntity findTarget(Squid squid, double range) {
        Player best = null;
        double bestD = range * range;
        boolean night = !squid.level().isDay() || io.github.neworangecatfish.btcf.nightmare.NightmareSquids.alwaysHostile();
        for (Player p : squid.level().players()) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive() || p.isPassenger()) {
                continue;
            }
            double d = p.distanceToSqr(squid);
            if (d >= bestD) {
                continue;
            }
            boolean dark = p.level().getMaxLocalRawBrightness(p.blockPosition()) <= 1
                    || io.github.neworangecatfish.btcf.nightmare.NightmareSquids.alwaysHostile();
            if (SquidRules.validPlayerTarget(night, MobRules.squidsAttackDryPlayers(), squid.hasLineOfSight(p), dark, p.isInWater())) {
                best = p;
                bestD = d;
            }
        }
        return best;
    }

    /** Owner playtest 2: squids go for adult zombies that carry nothing (to ride their heads), instead of zombies hunting squids. */
    public static boolean isCrabbableZombie(LivingEntity e) {
        return e instanceof Zombie && !e.isBaby() && !e.isVehicle();
    }

    /** Closest animal, villager or free zombie that passes {@link SquidRules#validSecondaryTarget}. */
    public static LivingEntity findSecondaryTarget(Squid squid, double range) {
        return findSecondaryTarget(squid, range, !squid.level().isDay());
    }

    public static LivingEntity findSecondaryTarget(Squid squid, double range, boolean night) {
        LivingEntity best = null;
        double bestD = range * range;
        Vec3 from = squid.position().add(0, squid.getBbHeight() / 2.0, 0);
        for (LivingEntity e : squid.level().getEntitiesOfClass(LivingEntity.class, squid.getBoundingBox().inflate(range))) {
            if (!(e instanceof net.minecraft.world.entity.animal.Animal || e instanceof net.minecraft.world.entity.npc.Villager || isCrabbableZombie(e))
                    || e instanceof Squid || !e.isAlive()) {
                continue;
            }
            double d = e.distanceToSqr(squid);
            if (d >= bestD) {
                continue;
            }
            boolean dark = e.level().getMaxLocalRawBrightness(e.blockPosition()) <= 1;
            Vec3 to = e.position().add(0, e.getBbHeight() / 2.0, 0);
            boolean clear = squid.level().clip(new net.minecraft.world.level.ClipContext(from, to,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, squid))
                    .getType() == net.minecraft.world.phys.HitResult.Type.MISS;
            if (SquidRules.validSecondaryTarget(night, dark, e.isInWater(), clear)) {
                best = e;
                bestD = d;
            }
        }
        return best;
    }

    /** Whole water blocks above the squid up to a limit; -1 when not in water. */
    public static float depthBeneathSurface(Squid squid, float max) {
        BlockPos pos = squid.blockPosition();
        var level = squid.level();
        boolean in = level.getFluidState(pos).is(FluidTags.WATER) || level.getFluidState(pos.above()).is(FluidTags.WATER);
        if (!in) {
            return -1.0F;
        }
        float depth = (float) (squid.getY() - pos.getY());
        for (int i = 1; depth < max; i++) {
            if (!level.getFluidState(pos.above(i)).is(FluidTags.WATER)) {
                break;
            }
            depth++;
        }
        return depth;
    }

    // ------------------------------------------------------------------ tentacle attack

    private static void attemptTentacle(Squid squid, SquidState s, LivingEntity t) {
        Vec3 from = squid.position().add(0, squid.getBbHeight() / 2.0, 0);
        Vec3 to = t.position().add(0, t.getBbHeight() / 2.0, 0);
        if (from.distanceToSqr(to) >= io.github.neworangecatfish.btcf.nightmare.NightmareSquids.startRangeSq(squid)) {
            return;
        }
        if (!squid.hasLineOfSight(t) && !io.github.neworangecatfish.btcf.nightmare.NightmareSquids.seesThroughWalls()) {
            return;
        }
        if (io.github.neworangecatfish.btcf.nightmare.NightmareSquids.skipHeadCrabbed(t)) {
            return;
        }
        launchTentacle(squid, s, to.subtract(from).normalize());
    }

    public static void launchTentacle(Squid squid, SquidState s, Vec3 unit) {
        s.tentacleTick = 0;
        s.tentacleCooldown = squid instanceof VoidSquid v ? v.tentacleCooldown()
                : io.github.neworangecatfish.btcf.nightmare.NightmareSquids.cooldown();
        Vec3 center = squid.position().add(0, squid.getBbHeight() / 2.0, 0);
        s.tentacleTip = center.add(unit.scale(io.github.neworangecatfish.btcf.nightmare.NightmareSquids.tentacleLength(squid)));
        io.github.neworangecatfish.btcf.mob.MobNetwork.sendTentacle(squid, 0, s.tentacleTip);
        if (squid.level() instanceof ServerLevel level) {
            level.playSound(null, squid.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.HOSTILE, 1.0F, 0.5F);
            level.playSound(null, squid.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.HOSTILE, 1.0F, 0.5F);
            if (squid.isInWater()) {
                level.sendParticles(ParticleTypes.BUBBLE, squid.getX(), squid.getY() + 0.5, squid.getZ(), 150, 1.0, 0.5, 1.0, 0.0);
                level.sendParticles(ParticleTypes.SPLASH, squid.getX(), squid.getY() + squid.getBbHeight(), squid.getZ(), 10, 1.0, 0.0, 1.0, 0.0);
            }
        }
    }

    public static Vec3 tentacleTip(Squid squid, SquidState s, int tick) {
        Vec3 center = squid.position().add(0, squid.getBbHeight() / 2.0, 0);
        return center.add(s.tentacleTip.subtract(center).scale(SquidRules.tipFraction(tick)));
    }

    private static void updateTentacle(Squid squid, SquidState s) {
        if (s.tentacleTick < 0) {
            return;
        }
        s.tentacleTick++;
        if (s.tentacleTick >= SquidRules.TENTACLE_DURATION) {
            s.tentacleTick = -1;
            return;
        }
        if (s.tentacleTick > SquidRules.TENTACLE_TURN) {
            return;
        }
        Vec3 tip = tentacleTip(squid, s, s.tentacleTick);
        AABB box = new AABB(tip.x - 0.1, tip.y - 0.1, tip.z - 0.1, tip.x + 0.1, tip.y + 0.1, tip.z + 0.1);
        for (LivingEntity e : squid.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (e instanceof Squid || e == squid.getVehicle()) {
                continue;
            }
            if (io.github.neworangecatfish.btcf.nightmare.NightmareSquids.parried(squid, s, e)) {
                s.tentacleTick = SquidRules.retractTick(s.tentacleTick);
                io.github.neworangecatfish.btcf.mob.MobNetwork.sendTentacle(squid, s.tentacleTick, s.tentacleTip);
                break;
            }
            s.tentacleTick = SquidRules.retractTick(s.tentacleTick);
            io.github.neworangecatfish.btcf.mob.MobNetwork.sendTentacle(squid, s.tentacleTick, s.tentacleTip);
            if (squid instanceof VoidSquid && !(e instanceof Player)) {
                e.hurt(squid.damageSources().generic(), 5.0F); // it pulls in players only; anything else is just struck
            } else if (!io.github.neworangecatfish.btcf.nightmare.NightmareSquids.teleportInstead(squid, e)) {
                fling(squid, e, true);
            }
            break;
        }
    }

    private static void fling(Squid squid, Entity target, boolean primary) {
        Entity mount = target.getVehicle();
        if (mount != null) {
            target.stopRiding();
        }
        if (primary && squid.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.3, 0.3, 0.3, 0.1);
            io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.SQUID_TENTACLE_FLING, target.getX(), target.getY(), target.getZ(), 0);
        }
        Vec3 v = target.getDeltaMovement();
        double[] f = SquidRules.fling(v.x, v.y, v.z, target.getX() - squid.getX(), target.getZ() - squid.getZ(),
                squid.getRandom().nextDouble(), squid.getRandom().nextDouble());
        if (target instanceof Player p && io.github.neworangecatfish.btcf.item.ToolBlocking.isBlocking(p)) {
            ItemStack held = p.getUseItem();
            if (!held.isEmpty()) {
                ItemEntity drop = new ItemEntity(p.level(), p.getX(), p.getY() + 1.0, p.getZ(), held.copy());
                drop.setDeltaMovement(f[0], v.y + 0.5, f[2]);
                drop.setPickUpDelay(10);
                p.level().addFreshEntity(drop);
                held.setCount(0);
                p.stopUsingItem();
            }
        } else {
            target.setDeltaMovement(f[0], f[1], f[2]);
            target.hurtMarked = true;
        }
        if (target instanceof net.minecraft.world.entity.animal.Animal animal) {
            animal.hurt(squid.damageSources().mobAttack(squid), 0.0F); // BTW: a zero damage hit that angers animals
        }
        if (mount != null) {
            fling(squid, mount, false);
        }
    }

    // ------------------------------------------------------------------ head crab

    private static void checkForHeadCrab(Squid squid, SquidState s) {
        if (squid.getVehicle() != null) {
            s.noReCrab = squid.getVehicle();
            s.reCrabCountdown = SquidRules.RE_CRAB_TICKS;
            return;
        }
        if (squid.getDeltaMovement().y >= 0.5) {
            return;
        }
        if (s.reCrabCountdown > 0) {
            s.reCrabCountdown--;
        } else {
            s.noReCrab = null;
        }
        boolean inWater = squid.isInWater();
        double r = inWater ? 0.25 : 0.5;
        for (LivingEntity e : squid.level().getEntitiesOfClass(LivingEntity.class, squid.getBoundingBox().inflate(r))) {
            boolean fits = squid instanceof VoidSquid ? VoidSquid.prey(e) && !e.isVehicle() : canBeHeadCrabbed(e, inWater);
            if (fits && e != s.noReCrab && squid.hasLineOfSight(e)) {
                squid.startRiding(e);
                squid.playSound(SoundEvents.SLIME_ATTACK, 1.0F, 1.0F + (squid.getRandom().nextFloat() - squid.getRandom().nextFloat()) * 0.2F);
                if (squid.getVehicle() == e) {
                    onHeadCrabbed(squid, e);
                }
                s.headCrabCounter = io.github.neworangecatfish.btcf.nightmare.NightmareSquids.headDelay();
                return;
            }
        }
    }

    /**
     * BTW getCanBeHeadCrabbed: a player who can be hurt, an animal (babies too) or a villager with nothing on it, also from a squid
     * in water; a grown wolf or zombie only from a squid on land. Tamed kinds other than wolves (cats, parrots, ocelots) never.
     */
    public static boolean canBeHeadCrabbed(LivingEntity e, boolean squidInWater) {
        if (!e.isAlive() || e.isVehicle()) {
            return false;
        }
        if (e instanceof Player p) {
            return !p.getAbilities().invulnerable && !p.isSpectator() && !p.isPassenger();
        }
        if (e instanceof Zombie) {
            // a zombie wading in water gets the squid on its head too (owner playtest 2)
            return (!squidInWater || e.isInWater()) && !e.isBaby();
        }
        if (e instanceof Wolf) {
            return !squidInWater && !e.isBaby();
        }
        if (e instanceof net.minecraft.world.entity.TamableAnimal || e instanceof net.minecraft.world.entity.animal.Ocelot) {
            return false;
        }
        return (e instanceof net.minecraft.world.entity.animal.Animal || e instanceof net.minecraft.world.entity.npc.Villager)
                && !e.isPassenger();
    }

    /** BTW onHeadCrabbedBySquid: an animal takes a hit of nothing and bolts, a zombie or villager only cries out. */
    private static void onHeadCrabbed(Squid squid, LivingEntity e) {
        if (e instanceof net.minecraft.world.entity.animal.Animal) {
            e.hurt(squid.damageSources().mobAttack(squid), 0.0F);
        } else if (e instanceof Zombie) {
            e.playSound(SoundEvents.ZOMBIE_DEATH, 1.0F, e.getVoicePitch());
        } else if (e instanceof net.minecraft.world.entity.npc.Villager) {
            e.playSound(SoundEvents.VILLAGER_HURT, 1.0F, e.getVoicePitch());
        }
    }

    /** Whether a squid sits on this entity's head. */
    public static boolean carriesSquid(Entity e) {
        for (Entity p : e.getPassengers()) {
            if (p instanceof Squid) {
                return true;
            }
        }
        return false;
    }

    /**
     * How high above its carrier's feet a squid sits (BTW getMountedHeightOffset of each carrier). A player's squid starts at eye
     * level: it covers the face, and the eye stays just under its box, so it is hit by looking up at it and not by every click.
     */
    public static double headOffset(LivingEntity carrier) {
        if (carrier instanceof Player p) {
            return p.getEyeHeight() + 0.045;
        }
        double h = carrier.getBbHeight();
        if (carrier instanceof net.minecraft.world.entity.animal.Chicken) {
            return h * 1.3;
        }
        if (carrier instanceof net.minecraft.world.entity.animal.Cow || carrier instanceof Wolf
                || carrier instanceof net.minecraft.world.entity.animal.Pig) {
            return h * 1.2;
        }
        if (carrier instanceof Zombie || carrier instanceof net.minecraft.world.entity.npc.Villager
                || carrier instanceof net.minecraft.world.entity.animal.Sheep) {
            return h;
        }
        return h * 0.75;
    }

    /** Zombies shrug the bite off, and so does a player under a soulforged steel helm (BTW isImmuneToHeadCrabDamage). */
    public static boolean immuneToBite(Entity carrier) {
        if (carrier instanceof Zombie) {
            return true;
        }
        if (!(carrier instanceof Player p)) {
            return false;
        }
        var helm = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(
                p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getItem());
        return helm != null && helm.getNamespace().equals(BtcfInfo.MOD_ID) && helm.getPath().equals("plate_helmet");
    }

    /** A squid on a head does not suffocate against a ceiling (BTW). */
    @SubscribeEvent
    public static void noSuffocating(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getEntity() instanceof Squid squid && isHeadCrab(squid)
                && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) {
            event.setCanceled(true);
        }
    }

    /** BTW canSwim: a mob with a squid on its head cannot stay afloat (zombies excepted). Players: WeightedSwimming. */
    @SubscribeEvent
    public static void sink(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide() || e instanceof Player || e instanceof Zombie || !e.isVehicle() || !e.isInWater()
                || !carriesSquid(e)) {
            return;
        }
        Vec3 m = e.getDeltaMovement();
        if (m.y > io.github.neworangecatfish.btcf.player.WeightedSwimming.SINK_SPEED) {
            e.setDeltaMovement(m.x, io.github.neworangecatfish.btcf.player.WeightedSwimming.SINK_SPEED, m.z);
        }
    }

    /** BTW: the bite of a squid on the head ignores armour and costs no hunger (Nightmare Mode: a little). */
    public static DamageSource headCrabSource(Squid squid) {
        return new DamageSource(squid.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(HEAD_CRAB_DAMAGE), squid);
    }

    public static final ResourceKey<DamageType> HEAD_CRAB_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(BtcfInfo.MOD_ID, "head_crab"));

    private static void headCrabTick(Squid squid, SquidState s) {
        Entity vehicle = squid.getVehicle();
        if (vehicle == null) {
            return;
        }
        if (--s.headCrabCounter <= 0) {
            if (!immuneToBite(vehicle)) {
                vehicle.hurt(headCrabSource(squid), 1.0F);
            }
            s.headCrabCounter = io.github.neworangecatfish.btcf.nightmare.NightmareSquids.headPeriod();
        }
        LivingEntity shared = vehicle instanceof Mob m && m.getTarget() != squid ? m.getTarget() : null;
        s.target = shared;
        if (shared != null && s.tentacleTick < 0 && s.tentacleCooldown <= 0 && squid.getRandom().nextInt(20) == 0) {
            attemptTentacle(squid, s, shared);
        }
        if (isPossessed(squid) && s.leapCountdown <= 0 && !squid.isInWater() && squid.getRandom().nextInt(100) == 0) {
            squid.stopRiding();
            possessedLeap(squid, s);
        }
    }

    // ------------------------------------------------------------------ possession

    public static void possessedLeap(Squid squid, SquidState s) {
        Vec3 v = squid.getDeltaMovement();
        squid.setDeltaMovement(v.x, 1.0, v.z);
        squid.hurtMarked = true;
        s.leapCountdown = SquidRules.LEAP_COOLDOWN;
        s.ghastRoll = squid.getRandom().nextFloat();
        if (squid.isInWater()) {
            s.leapPropulsion = SquidRules.LEAP_PROPULSION;
            squid.playSound(SoundEvents.PLAYER_SPLASH, 1.0F, squid.getRandom().nextFloat() * 0.1F + 0.5F);
        } else {
            s.leapPropulsion = 0;
            squid.playSound(SoundEvents.SLIME_ATTACK, 1.0F, squid.getRandom().nextFloat() * 0.1F + 0.5F);
        }
    }

    private static void possessedTick(Squid squid, SquidState s) {
        if (!squid.isInWater() && squid.getAirSupply() % 100 == 0) {
            squid.setAirSupply(300);
        }
        if (s.leapPropulsion > 0) {
            if (squid.isInWater()) {
                Vec3 v = squid.getDeltaMovement();
                squid.setDeltaMovement(v.x, 1.0, v.z);
            }
            s.leapPropulsion--;
        }
        if (s.target == null && squid.isInWater() && s.leapCountdown <= 0 && depthBeneathSurface(squid, 4.0F) < SquidRules.ATTACK_DEPTH
                && squid.getRandom().nextInt(50) == 0) {
            possessedLeap(squid, s);
        }
        if (squid.getVehicle() == null && !squid.isInWater() && !squid.onGround()) {
            if (s.ghastRoll <= SquidRules.GHAST_CHANCE && squid.getDeltaMovement().y <= 0.0) {
                convertToGhast(squid);
            }
        } else if (!squid.isInWater() || squid.getDeltaMovement().y <= 0.0) {
            s.ghastRoll = 1.0F;
        }
    }

    private static void convertToGhast(Squid squid) {
        if (!(squid.level() instanceof ServerLevel level)) {
            return;
        }
        Ghast ghast = EntityType.GHAST.create(level);
        if (ghast == null) {
            return;
        }
        ghast.moveTo(squid.getX(), squid.getY(), squid.getZ(), squid.getYRot(), 0.0F);
        if (!level.noCollision(ghast) || level.containsAnyLiquid(ghast.getBoundingBox())) {
            return;
        }
        level.levelEvent(2001, squid.blockPosition(), net.minecraft.world.level.block.Block.getId(net.minecraft.world.level.block.Blocks.SOUL_SAND.defaultBlockState()));
        // achievement hook (docs/advancement-events.md): credit the players around the squid
        io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.fireNear(level, squid.blockPosition(), 32.0,
                "squid_transforms_into_ghast", java.util.Map.of());
        squid.discard();
        ghast.setPersistenceRequired();
        level.addFreshEntity(ghast);
    }
}
