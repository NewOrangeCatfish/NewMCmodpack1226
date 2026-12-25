package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.WitchNightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.WitchNightmareRules.Minion;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode witches (nm055), read from Nightmare Mode 1.1.6 (elmi2305, MIT; new code): a witch that has hunted a player for a
 * while calls minions (silverfish, spiders; eclipsed witches call stranger ones), throws an Ender pearl after a potion at a player
 * more than 16 blocks away, drops experience bottles, witch wart and (Blood Moon) blood orbs, and an eclipsed witch hops away when hit.
 * Health, speed and follow range are in {@link NightmareMobs}; numbers in {@link WitchNightmareRules}.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareWitches {
    private static final String COUNTDOWN = "btcf_nm_witch_count";
    private static final String SUMMONED = "btcf_nm_witch_summons";

    private NightmareWitches() {}

    /** A new witch may start out eclipsed (while an eclipse is on, or 1 in 10 with Evolved Mobs). */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || e.loadedFromDisk() || !(e.getEntity() instanceof Witch w) || !NightmareState.enabled()) {
            return;
        }
        if (NightmareState.evolvedMobs() && w.getRandom().nextInt(10) == 0) {
            w.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
        }
    }

    public static int summons(Witch w) {
        return w.getPersistentData().getInt(SUMMONED);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Witch w) || w.level().isClientSide() || !NightmareState.enabled() || NightmareState.bloodMoon()) {
            return;
        }
        tickWitch(w, w.getRandom().nextInt(WitchNightmareRules.countdownBound(NightmareState.stage().progress())));
    }

    /** A witch that sees a player within 24 blocks calls lightning onto an uncharged creeper near it, at most every 10 seconds. */
    @SubscribeEvent
    public static void onStrikeTick(LivingEvent.LivingTickEvent e) {
        if (e.getEntity() instanceof Witch w && !w.level().isClientSide() && NightmareState.enabled()
                && w.getTarget() instanceof Player p && w.distanceToSqr(p) < 576.0 && w.getSensing().hasLineOfSight(p)) {
            strikeStep(w);
        }
    }

    private static final String CHARGE = "btcf_nm_witch_strike";
    public static final int STRIKE_COOLDOWN = 200;

    /** One tick of the strike counter; true when lightning fell. */
    public static boolean strikeStep(Witch w) {
        int wait = Math.min(w.getPersistentData().getInt(CHARGE) + 1, STRIKE_COOLDOWN);
        w.getPersistentData().putInt(CHARGE, wait);
        if (wait < STRIKE_COOLDOWN || w.tickCount % 20 != 0 || !(w.level() instanceof ServerLevel level)) {
            return false;
        }
        for (Creeper creeper : level.getEntitiesOfClass(Creeper.class, w.getBoundingBox().inflate(10.0, 4.0, 10.0),
                c -> c.isAlive() && !c.isPowered())) {
            var bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt == null) {
                return false;
            }
            creeper.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 1000));
            bolt.moveTo(creeper.getX(), creeper.getY(), creeper.getZ());
            level.addFreshEntity(bolt);
            w.getPersistentData().putInt(CHARGE, 0);
            return true;
        }
        return false;
    }

    /** One tick of the summon counter with a given gain. Returns true when it summoned. */
    public static boolean tickWitch(Witch w, int gain) {
        int count = w.getPersistentData().getInt(COUNTDOWN) + gain;
        boolean eclipsed = NightmareMobs.isEclipsed(w);
        if (count > WitchNightmareRules.summonThreshold(eclipsed) && w.getTarget() instanceof Player p && !p.getAbilities().instabuild && !p.isSpectator()) {
            if (summons(w) < WitchNightmareRules.MAX_SUMMONS) {
                w.getPersistentData().putInt(SUMMONED, summons(w) + 1);
                summon(w, p);
            }
            count = WitchNightmareRules.countdownReset(w.getRandom().nextInt(15));
            w.getPersistentData().putInt(COUNTDOWN, count);
            return true;
        }
        w.getPersistentData().putInt(COUNTDOWN, count);
        return false;
    }

    /** Calls the minions: plain ones next to the witch, eclipse ones scattered up to 7 blocks away. */
    public static void summon(Witch w, Player target) {
        if (!(w.level() instanceof ServerLevel level)) {
            return;
        }
        boolean eclipsed = NightmareMobs.isEclipsed(w);
        if (!eclipsed) {
            boolean nether = io.github.neworangecatfish.btcf.spawn.WorldProgressData.get(level.getServer()).netherReached
                    && level.dimension() != Level.END;
            Minion kind = WitchNightmareRules.plainMinion(nether, w.getRandom().nextInt(4), w.getRandom().nextInt(16));
            int n = WitchNightmareRules.plainCount(kind);
            for (int i = 0; i < n; i++) {
                Mob m = create(level, kind, w);
                if (m != null) {
                    place(m, w.getX(), w.getY(), w.getZ(), w);
                    m.setTarget(target);
                    level.addFreshEntity(m);
                }
            }
            if (kind == Minion.SPIDER_AND_CREEPER) {
                Creeper c = EntityType.CREEPER.create(level);
                if (c != null) {
                    place(c, w.getX(), w.getY(), w.getZ(), w);
                    c.setTarget(target);
                    level.addFreshEntity(c);
                }
            }
            return;
        }
        for (int i = 0; i < 3; i++) {
            Minion kind = WitchNightmareRules.eclipseMinion(w.getRandom().nextInt(4));
            int x = Mth_floor(w.getX()) + w.getRandom().nextInt(15) - 7;
            int z = Mth_floor(w.getZ()) + w.getRandom().nextInt(15) - 7;
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
            if (w.getY() + 5 < y) {
                x = Mth_floor(w.getX());
                z = Mth_floor(w.getZ());
                y = (int) (w.getY() + 2);
            }
            Mob m = create(level, kind, w);
            if (m == null) {
                continue;
            }
            place(m, x + 0.5, y, z + 0.5, w);
            m.setTarget(target);
            m.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
            level.addFreshEntity(m);
            if (kind == Minion.STACK) {
                Mob skeleton = EntityType.WITHER_SKELETON.create(level);
                if (skeleton != null) {
                    place(skeleton, x + 0.5, y, z + 0.5, w);
                    skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
                    level.addFreshEntity(skeleton);
                    skeleton.startRiding(m);
                    Mob squid = EntityType.SQUID.create(level);
                    if (squid != null) {
                        place(squid, x + 0.5, y, z + 0.5, w);
                        level.addFreshEntity(squid);
                        squid.startRiding(skeleton);
                    }
                }
            }
        }
    }

    private static int Mth_floor(double v) {
        return net.minecraft.util.Mth.floor(v);
    }

    private static void place(Mob m, double x, double y, double z, Entity like) {
        m.moveTo(x, y, z, like.getYRot(), like.getXRot());
    }

    private static Mob create(ServerLevel level, Minion kind, Witch w) {
        Mob m = switch (kind) {
            case SILVERFISH -> EntityType.SILVERFISH.create(level);
            case SPIDER, SPIDER_AND_CREEPER, STACK -> EntityType.SPIDER.create(level);
            case JUNGLE_SPIDER -> io.github.neworangecatfish.btcf.mob.BtcfMobs.JUNGLE_SPIDER.get().create(level);
            case WITHER_SKELETON -> {
                Mob s = EntityType.WITHER_SKELETON.create(level);
                if (s != null) {
                    s.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                }
                yield s;
            }
            case SLIME -> {
                Slime s = EntityType.SLIME.create(level);
                if (s != null) {
                    s.setSize(WitchNightmareRules.slimeSize(w.getRandom().nextInt(4)), true);
                }
                yield s;
            }
            case BLAZE -> EntityType.BLAZE.create(level);
        };
        return m;
    }

    /** After the witch throws a potion at a player more than 16 blocks off it throws an Ender pearl toward them as well. */
    @SubscribeEvent
    public static void onPotion(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || e.loadedFromDisk() || !(e.getEntity() instanceof ThrownPotion potion)
                || !(potion.getOwner() instanceof Witch w) || !NightmareState.enabled()
                || !(w.getTarget() instanceof Player target) || w.distanceToSqr(target) <= WitchNightmareRules.PEARL_DISTANCE_SQ) {
            return;
        }
        ThrownEnderpearl pearl = new ThrownEnderpearl(w.level(), w);
        double dx = target.getX() - w.getX();
        double dz = target.getZ() - w.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len > 1.0E-4) {
            pearl.setDeltaMovement(dx / len * WitchNightmareRules.PEARL_SPEED, 0.0, dz / len * WitchNightmareRules.PEARL_SPEED);
        }
        w.level().addFreshEntity(pearl);
    }

    /** An eclipsed witch hops 3 to 5 blocks to the side when hit, one time in four. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof Witch w) || w.level().isClientSide() || !NightmareState.enabled()) {
            return;
        }
        if (WitchNightmareRules.hopsWhenHit(w.getRandom().nextInt(4), NightmareMobs.isEclipsed(w))) {
            hop(w);
        }
    }

    public static boolean hop(Witch w) {
        int dx = (w.getRandom().nextBoolean() ? -1 : 1) * (w.getRandom().nextInt(3) + 3);
        int dz = (w.getRandom().nextBoolean() ? -1 : 1) * (w.getRandom().nextInt(3) + 3);
        BlockPos to = BlockPos.containing(w.getX() + dx, w.getY() + w.getRandom().nextInt(4) - 2, w.getZ() + dz);
        if (!w.level().getBlockState(to).isAir()) {
            int y = w.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, to.getX(), to.getZ());
            to = Math.abs(y - w.getY()) > 5 ? BlockPos.containing(to.getX(), w.getY(), to.getZ()) : new BlockPos(to.getX(), y, to.getZ());
        }
        if (!w.level().getBlockState(to).getCollisionShape(w.level(), to).isEmpty()) {
            return false;
        }
        w.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
        return true;
    }

    /** One of the three extra Magic Monsters drops; empty when the roll lands on an item the port does not have. */
    public static ItemStack magicDrop(Witch w, java.util.function.IntUnaryOperator roll) {
        String[] names = NightmareMobs.isEclipsed(w) ? WitchNightmareRules.ECLIPSE_DROPS
                : w.level().dimension() == Level.NETHER ? WitchNightmareRules.NETHER_DROPS : WitchNightmareRules.OVERWORLD_DROPS;
        int[] weights = NightmareMobs.isEclipsed(w) ? WitchNightmareRules.ECLIPSE_WEIGHTS
                : w.level().dimension() == Level.NETHER ? WitchNightmareRules.NETHER_WEIGHTS : WitchNightmareRules.OVERWORLD_WEIGHTS;
        String name = names[WitchNightmareRules.weighted(weights, roll)];
        if (name.isEmpty()) {
            return ItemStack.EMPTY;
        }
        var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(name));
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        if (item == Items.POTION) {
            net.minecraft.world.item.alchemy.PotionUtils.setPotion(stack, net.minecraft.world.item.alchemy.Potions.WATER);
        }
        return stack;
    }

    /** Experience bottles and witch wart for every witch a player kills; blood orbs on a Blood Moon are added by {@link NightmareDrops}. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof Witch w) || w.level().isClientSide() || !NightmareState.enabled()
                || !(e.getSource().getEntity() instanceof Player)) {
            return;
        }
        int looting = e.getLootingLevel();
        int bottles = 0;
        for (int i = 0; i < WitchNightmareRules.expBottleRolls(looting); i++) {
            if (w.getRandom().nextInt(WitchNightmareRules.expBottleBound(looting)) == 0) {
                bottles++;
            }
        }
        if (bottles > 0) {
            e.getDrops().add(new ItemEntity(w.level(), w.getX(), w.getY(), w.getZ(), new ItemStack(Items.EXPERIENCE_BOTTLE, bottles)));
        }
        if (NightmareToggles.magicMonsters()) {
            for (int i = 0; i < 3; i++) {
                ItemStack extra = magicDrop(w, w.getRandom()::nextInt);
                if (!extra.isEmpty()) {
                    e.getDrops().add(new ItemEntity(w.level(), w.getX(), w.getY(), w.getZ(), extra));
                }
            }
        }
        if (w.getRandom().nextInt(WitchNightmareRules.wartBound(NightmareState.bloodMoon())) == 0) {
            int n = w.getRandom().nextInt(2);
            if (n > 0) {
                e.getDrops().add(new ItemEntity(w.level(), w.getX(), w.getY(), w.getZ(), new ItemStack(BtcfItems.get("witch_wart"), n)));
            }
        }
    }
}
