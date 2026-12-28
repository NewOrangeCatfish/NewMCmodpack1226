package io.github.neworangecatfish.btcf.endfight;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.endfight.EmperorRules;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import io.github.neworangecatfish.btcf.mea.DriedCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Ender Dragon of the Elemental Trial's last phase follows Nightmare Mode's rules (docs/NIGHTMARE_DATA.md, "End
 * fight"): fireballs with riders, a cap on big hits and lightning on the player who breaks a crystal. Off unless
 * {@code endfight.emperor-rules} is on. The charge and the crystal proximity blast are not ported yet.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class EmperorEvents {
    private static final String TIMER = "btcf_emperor_fireball";
    private static final String CHARGE_CD = "btcf_emperor_charge_cd";
    private static final double REACH = 80;

    private EmperorEvents() {
    }

    private static volatile Boolean forced;

    /** For the GameTests. */
    public static void forceOn(Boolean v) {
        forced = v;
    }

    /** On when the config says so, or while Nightmare Mode is on (the rules are Nightmare's). */
    private static boolean forcedOrConfig() {
        Boolean f = forced;
        return f != null ? f : (BtcfConfig.endfightEmperorRules() || NightmareState.enabled());
    }

    public static boolean on(Entity e) {
        return !e.level().isClientSide && e.level().dimension() == Level.END && forcedOrConfig();
    }

    private static boolean on(Object unused, ServerLevel level) {
        return level.dimension() == Level.END && forcedOrConfig();
    }

    @SubscribeEvent
    public static void capBigHits(LivingHurtEvent e) {
        if (e.getEntity() instanceof EnderDragon d && on(d)) {
            e.setAmount(EmperorRules.capHit(e.getAmount()));
        }
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof EnderDragon d) || !on(d) || !(d.level() instanceof ServerLevel level)) {
            return;
        }
        var data = d.getPersistentData();
        if (!data.contains(CHARGE_CD)) {
            data.putInt(CHARGE_CD, EmperorRules.firstChargeCooldown(level.random.nextInt(400)));
        }
        data.putInt(CHARGE_CD, data.getInt(CHARGE_CD) - 1);
        int t = data.getInt(TIMER) + 1;
        if (t < EmperorRules.FIREBALL_EVERY) {
            data.putInt(TIMER, t);
            return;
        }
        data.putInt(TIMER, 0);
        Player target = level.getNearestPlayer(d, REACH);
        if (target == null || target.isCreative() || target.isSpectator()) {
            return;
        }
        boolean charging = d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.CHARGING_PLAYER;
        if (EmperorRules.startsCharge(true, charging, data.getInt(CHARGE_CD), level.random.nextInt(20))) {
            startCharge(d, target);
            return;
        }
        launchFireball(level, d, target);
    }

    /** The vanilla charge phase, aimed at the player's position; the next one waits {@code 200 + rand(200)} ticks. Public for the GameTests. */
    public static void startCharge(EnderDragon d, LivingEntity target) {
        d.getPhaseManager().setPhase(EnderDragonPhase.CHARGING_PLAYER);
        d.getPhaseManager().getPhase(EnderDragonPhase.CHARGING_PLAYER).setTarget(target.position());
        d.getPersistentData().putInt(CHARGE_CD, EmperorRules.chargeCooldown(d.getRandom().nextInt(200)));
    }

    /** A crystal blows up (power 6, with fire) when a player comes within 2 blocks. */
    @SubscribeEvent
    public static void crystalProximity(net.minecraftforge.event.TickEvent.LevelTickEvent e) {
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END || !(e.level instanceof ServerLevel level)
                || level.dimension() != Level.END || !on(null, level)
                || level.getGameTime() % 10 != 0) {
            return;
        }
        for (EndCrystal c : level.getEntities(EntityType.END_CRYSTAL, x -> x.isAlive())) {
            Player p = level.getNearestPlayer(c, c.isPassenger() ? 1.0 : EmperorRules.CRYSTAL_PROXIMITY); // riding: 1 block
            if (p != null && !p.isCreative() && !p.isSpectator()) {
                c.discard();
                level.explode(c, c.getX(), c.getY(), c.getZ(), EmperorRules.CRYSTAL_BLAST_POWER, true, Level.ExplosionInteraction.BLOCK);
            }
        }
    }

    /** Crystals are immune to explosions (no chain reaction). */
    @SubscribeEvent
    public static void crystalsSurviveBlasts(net.minecraftforge.event.level.ExplosionEvent.Detonate e) {
        if (e.getLevel().dimension() == Level.END && forcedOrConfig()) {
            e.getAffectedEntities().removeIf(x -> x instanceof EndCrystal);
        }
    }

    /** One large fireball at the player, with a rider by the odds of {@link EmperorRules#rider}. Public for the GameTests. */
    public static LargeFireball launchFireball(ServerLevel level, EnderDragon d, LivingEntity target) {
        Vec3 from = d.head.position().add(0, 0.5, 0);
        Vec3 aim = target.getEyePosition().subtract(from);
        LargeFireball fb = new LargeFireball(level, d, aim.x, aim.y, aim.z, 1);
        fb.setPos(from.x, from.y, from.z);
        level.addFreshEntity(fb);
        Entity rider = createRider(level, EmperorRules.rider(level.random.nextFloat()), fb);
        if (rider != null) {
            level.addFreshEntity(rider);
            rider.startRiding(fb, true);
        }
        return fb;
    }

    static Entity createRider(ServerLevel level, EmperorRules.Rider kind, Entity at) {
        Entity rider = switch (kind) {
            case NONE -> null;
            case TNT -> {
                PrimedTnt tnt = new PrimedTnt(level, at.getX(), at.getY(), at.getZ(), null);
                tnt.setFuse(60);
                yield tnt;
            }
            case WITHER_SKELETON -> EntityType.WITHER_SKELETON.create(level);
            case CHARGED_CREEPER -> EntityType.CREEPER.create(level);
            case DIRE_WOLF -> BtcfMobs.DIRE_WOLF.get().create(level);
            case WITCH -> EntityType.WITCH.create(level);
        };
        if (rider == null) {
            return null;
        }
        rider.moveTo(at.getX(), at.getY(), at.getZ());
        if (rider instanceof Mob mob) {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at.blockPosition()), MobSpawnType.EVENT, null, null);
            if (kind == EmperorRules.Rider.WITHER_SKELETON && level.random.nextBoolean()) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
            }
            if (mob instanceof Creeper creeper) {
                var tag = creeper.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                tag.putBoolean("powered", true);
                creeper.load(tag);
                creeper.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 60, 0, false, false));
            }
            mob.setPersistenceRequired();
        }
        return rider;
    }

    @SubscribeEvent
    public static void handBreak(AttackEntityEvent e) {
        if (e.getTarget() instanceof EndCrystal c && on(c) && !DriedCrystal.isDried(c)) {
            crystalLightning(e.getEntity());
        }
    }

    @SubscribeEvent
    public static void arrowBreak(ProjectileImpactEvent e) {
        Projectile p = e.getProjectile();
        if (e.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof EndCrystal c && on(c) && !DriedCrystal.isDried(c)
                && p.getOwner() instanceof Player player) {
            crystalLightning(player);
        }
    }

    /** Lightning on the player who broke a crystal: magic damage and a string of debuffs, softened by steel armor. */
    public static void crystalLightning(Player player) {
        if (!(player.level() instanceof ServerLevel level) || player.isCreative() || player.isSpectator()) {
            return;
        }
        int stage = NightmareState.stage().progress();
        int s = EmperorRules.steelPoints(
                path(player, EquipmentSlot.FEET).equals("plate_boots"),
                path(player, EquipmentSlot.LEGS).equals("plate_leggings"),
                path(player, EquipmentSlot.CHEST).equals("plate_breastplate"),
                path(player, EquipmentSlot.HEAD).equals("plate_helmet") || path(player, EquipmentSlot.HEAD).equals("ender_spectacles"));
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(player.position());
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        player.hurt(level.damageSources().magic(), EmperorRules.crystalLightningDamage(stage, level.random.nextInt(4)));
        effect(player, MobEffects.MOVEMENT_SLOWDOWN, EmperorRules.slownessTicks(s), EmperorRules.slownessLevel(s, stage));
        effect(player, MobEffects.DIG_SLOWDOWN, EmperorRules.fatigueTicks(s), 3);
        effect(player, MobEffects.CONFUSION, EmperorRules.dazeTicks(s), 0);
        effect(player, MobEffects.BLINDNESS, EmperorRules.dazeTicks(s), 0);
        effect(player, MobEffects.WEAKNESS, EmperorRules.weaknessTicks(s), 1);
    }

    private static void effect(Player p, net.minecraft.world.effect.MobEffect fx, int ticks, int amp) {
        if (ticks > 0) {
            p.addEffect(new MobEffectInstance(fx, ticks, amp));
        }
    }

    private static String path(Player p, EquipmentSlot slot) {
        ItemStack st = p.getItemBySlot(slot);
        return st.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
    }
}
