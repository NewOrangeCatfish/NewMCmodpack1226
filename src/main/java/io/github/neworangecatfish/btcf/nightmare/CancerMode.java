package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.CancerRules;
import io.github.neworangecatfish.btcf.net.BtcfNetwork;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Nightmare Mode challenge Cancer Mode, the add-on's April Fools patch (rules read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code):
 * crafted tools come out damaged, one block break in 8 explodes, wooden doors sometimes scream, creepers jump onto a player who looks away
 * and leave primed TNT, jumps bend, random mob sounds play, sleepers are thrown into the sky, the hotbar shuffles and strays Withers
 * appear. Mobs reach 7 blocks (in {@code MeleeAttackGoalMixin}); the rainbow sky and warped drawing are client side
 * ({@code nightmare/client/CancerClient}). Not ported: the world generation changes (lava oceans, corrupted noise), the main menu logo,
 * edge-safe sneaking off and the Wither AI range. Switched by the server config {@code nightmare.cancer-mode}; numbers in {@link CancerRules}.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class CancerMode {
    public static final String INTERVAL = "btcf_cancer_interval";

    /** On a client: whether the server said Cancer Mode is on (set by the Cancer packet). */
    public static volatile boolean clientOn;

    private CancerMode() {}

    /** Whether Cancer Mode is on for the side this player lives on: the config on a server, the packet on a client. */
    public static boolean on(Player p) {
        return p.level().isClientSide ? clientOn : NightmareToggles.cancer();
    }

    private static final List<SoundEvent> SOUNDS = List.of(
            SoundEvents.ZOMBIE_AMBIENT, SoundEvents.ZOMBIE_HURT, SoundEvents.ZOMBIE_DEATH, SoundEvents.CREEPER_HURT,
            SoundEvents.CREEPER_DEATH, SoundEvents.SPIDER_AMBIENT, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_DEATH,
            SoundEvents.SKELETON_AMBIENT, SoundEvents.SKELETON_HURT, SoundEvents.SKELETON_DEATH, SoundEvents.GHAST_AMBIENT,
            SoundEvents.GHAST_SCREAM, SoundEvents.GHAST_DEATH, SoundEvents.ENDERMAN_DEATH, SoundEvents.ENDERMAN_HURT,
            SoundEvents.ITEM_BREAK, SoundEvents.GENERIC_DRINK, SoundEvents.GENERIC_EAT, SoundEvents.PLAYER_LEVELUP,
            SoundEvents.PLAYER_HURT, SoundEvents.PLAYER_SPLASH, SoundEvents.SLIME_SQUISH, SoundEvents.ANVIL_LAND,
            SoundEvents.ANVIL_USE, SoundEvents.ANVIL_BREAK, SoundEvents.GHAST_SHOOT, SoundEvents.FLINTANDSTEEL_USE,
            SoundEvents.PIG_AMBIENT, SoundEvents.PIG_DEATH, SoundEvents.COW_AMBIENT, SoundEvents.COW_HURT,
            SoundEvents.COW_DEATH, SoundEvents.CHICKEN_AMBIENT, SoundEvents.CHICKEN_HURT, SoundEvents.WOODEN_DOOR_CLOSE);

    /** Blocks a mob reaches further than normal (read by {@code MeleeAttackGoalMixin}): 5 under Cancer Mode, else 0. */
    public static double reachBonus() {
        return NightmareToggles.cancer() ? CancerRules.MELEE_REACH - CancerRules.VANILLA_MELEE_REACH : 0.0;
    }

    // ---- crafting, breaking, doors ----

    /** A crafted tool, weapon or armour comes out with random damage (never broken). */
    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent e) {
        if (e.getEntity().level().isClientSide || !NightmareToggles.cancer()) {
            return;
        }
        damageCrafted(e.getCrafting(), e.getEntity().getRandom());
    }

    public static void damageCrafted(ItemStack stack, RandomSource random) {
        if (stack.isDamageableItem()) {
            stack.setDamageValue(CancerRules.craftDamage(random.nextGaussian(), stack.getMaxDamage()));
        }
    }

    /** One block break in 8 explodes (power 1.5 to 2.5, no fire). */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !NightmareToggles.cancer() || e.getPlayer().isCreative()) {
            return;
        }
        if (level.random.nextInt(CancerRules.BREAK_EXPLOSION_ODDS) == 0) {
            explodeAt(level, e.getPos());
        }
    }

    public static void explodeAt(ServerLevel level, BlockPos pos) {
        explodeAt(level, pos, CancerRules.breakExplosionPower(level.random.nextFloat()));
    }

    public static void explodeAt(ServerLevel level, BlockPos pos, float power) {
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, power, Level.ExplosionInteraction.BLOCK);
    }

    /** A wooden door opened once in 100 times makes a ghast scream. */
    @SubscribeEvent
    public static void onDoor(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !NightmareToggles.cancer()
                || !level.getBlockState(e.getPos()).is(BlockTags.WOODEN_DOORS)) {
            return;
        }
        if (level.random.nextInt(CancerRules.DOOR_SCREAM_ODDS) == 0) {
            level.playSound(null, e.getPos(), SoundEvents.GHAST_SCREAM, SoundSource.BLOCKS, 4.0F, 1.0F);
        }
    }

    // ---- creepers ----

    /** A creeper within 9 blocks of a player who looks away from it jumps onto the player. */
    @SubscribeEvent
    public static void onCreeperTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Creeper creeper) || creeper.level().isClientSide || !NightmareToggles.cancer()) {
            return;
        }
        if (creeper.getTarget() instanceof Player player && creeper.distanceToSqr(player) < CancerRules.CREEPER_TELEPORT_RANGE_SQ
                && isLookingAway(player, creeper)) {
            creeper.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
            creeper.getNavigation().stop();
        }
    }

    public static boolean isLookingAway(Player player, Creeper creeper) {
        Vec3 look = player.getLookAngle();
        Vec3 to = new Vec3(creeper.getX() - player.getX(), creeper.getY() - player.getEyeY(), creeper.getZ() - player.getZ());
        if (to.lengthSqr() < 1.0E-6) {
            return false;
        }
        return CancerRules.isBehind(look.dot(to.normalize()));
    }

    /** A creeper explosion also lights a block of TNT at the creeper. */
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Start e) {
        if (e.getLevel().isClientSide || !NightmareToggles.cancer() || !(e.getExplosion().getExploder() instanceof Creeper creeper)) {
            return;
        }
        PrimedTnt tnt = new PrimedTnt(e.getLevel(), creeper.getX(), creeper.getY(), creeper.getZ(), creeper);
        e.getLevel().addFreshEntity(tnt);
    }

    // ---- the player ----

    /** One jump in 6 is bent up or down. */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !NightmareToggles.cancer()) {
            return;
        }
        if (p.getRandom().nextInt(CancerRules.JUMP_WOBBLE_ODDS) == 0) {
            double bend = p.getRandom().nextFloat() * CancerRules.JUMP_WOBBLE * (p.getRandom().nextBoolean() ? 1 : -1);
            p.setDeltaMovement(p.getDeltaMovement().add(0, bend, 0));
            p.hurtMarked = true;
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) {
            return;
        }
        if (p.tickCount % 100 == 2) {
            BtcfNetwork.sendCancer(p, NightmareToggles.cancer());
        }
        if (!NightmareToggles.cancer()) {
            return;
        }
        int interval = p.getPersistentData().contains(INTERVAL) ? p.getPersistentData().getInt(INTERVAL) : CancerRules.SOUND_INTERVAL_START;
        if (p.tickCount % interval != interval - 1) {
            return;
        }
        chaosStep(p, interval);
    }

    /** One step of the chaos that runs every 10 to 40 ticks: a random sound, a sleeper thrown away, the interval nudged, a shuffled hotbar. */
    public static void chaosStep(ServerPlayer p, int interval) {
        RandomSource r = p.getRandom();
        playRandomSound(p);
        if (p.isSleepingLongEnough()) {
            tossSleeper(p);
        }
        p.getPersistentData().putInt(INTERVAL, CancerRules.nextSoundInterval(interval, r.nextInt(32), r.nextBoolean()));
        if (r.nextInt(CancerRules.HOTBAR_SHUFFLE_ODDS) == 0) {
            shuffleHotbar(p, r);
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        if (r.nextInt(CancerRules.WITHER_ODDS) == 0 && p.level() instanceof ServerLevel level) {
            spawnStrayWither(level, p);
        }
    }

    public static void playRandomSound(Player p) {
        SoundEvent s = SOUNDS.get(p.getRandom().nextInt(SOUNDS.size()));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    /** Wakes a sleeper and throws them up to 300 blocks away to a height of 250, with a few seconds of near invulnerability. */
    public static void tossSleeper(ServerPlayer p) {
        RandomSource r = p.getRandom();
        double x = p.getX() + (r.nextBoolean() ? 1 : -1) * r.nextInt(CancerRules.SLEEP_TELEPORT_RANGE);
        double z = p.getZ() + (r.nextBoolean() ? 1 : -1) * r.nextInt(CancerRules.SLEEP_TELEPORT_RANGE);
        p.stopSleepInBed(true, true);
        p.teleportTo(p.serverLevel(), x, CancerRules.SLEEP_TELEPORT_Y, z, p.getYRot(), p.getXRot());
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, CancerRules.SLEEP_RESISTANCE_TICKS,
                CancerRules.SLEEP_RESISTANCE_AMPLIFIER));
    }

    /** Shuffles the nine hotbar slots. */
    public static void shuffleHotbar(Player p, RandomSource r) {
        var items = p.getInventory().items;
        for (int i = 8; i > 0; i--) {
            int j = r.nextInt(i + 1);
            ItemStack t = items.get(i);
            items.set(i, items.get(j));
            items.set(j, t);
        }
    }

    /** A Wither with very little health (world day count plus one, divided by 4000) appears 150 blocks up near the player. */
    public static void spawnStrayWither(ServerLevel level, Player p) {
        WitherBoss wither = EntityType.WITHER.create(level);
        if (wither == null) {
            return;
        }
        RandomSource r = p.getRandom();
        wither.moveTo(p.getX() + (r.nextBoolean() ? 1 : -1) * r.nextInt(30), 150, p.getZ() + (r.nextBoolean() ? 1 : -1) * r.nextInt(30));
        wither.setHealth(Math.max(1.0F, (float) level.getDayTime() / 4000.0F + 1.0F));
        level.addFreshEntity(wither);
    }

    // ---- Withers ----

    private static final String WITHER_AI_OFF = "btcf_nm_cancer_no_ai";

    private static boolean playerWithinAiRange(WitherBoss w) {
        return w.level().players().stream().anyMatch(p -> p.isAlive() && !p.isCreative() && !p.isSpectator()
                && p.distanceToSqr(w) <= CancerRules.WITHER_AI_RANGE * CancerRules.WITHER_AI_RANGE);
    }

    /** Switches a Wither's AI off while nobody is near; gives it back (also after Cancer Mode was turned off). */
    public static void witherAi(WitherBoss w, boolean cancer, boolean playerNear) {
        boolean off = cancer && !playerNear && !(w instanceof BloodWither);
        if (off && !w.isNoAi()) {
            w.setNoAi(true);
            w.getPersistentData().putBoolean(WITHER_AI_OFF, true);
        } else if (!off && w.getPersistentData().getBoolean(WITHER_AI_OFF)) {
            w.setNoAi(false);
            w.getPersistentData().remove(WITHER_AI_OFF);
        }
    }

    /** A Wither without a target goes away at height 63 or lower, or after 5000 ticks. */
    @SubscribeEvent
    public static void onWitherTick(LivingEvent.LivingTickEvent e) {
        // the Blood Wither runs its own AI and never leaves (Nightmare Mode's EntityBloodWither overrides both)
        if (!(e.getEntity() instanceof WitherBoss w) || w instanceof BloodWither
                || w instanceof io.github.neworangecatfish.btcf.underworld.mob.AwakenedWither || w.level().isClientSide) {
            return;
        }
        boolean cancer = NightmareToggles.cancer();
        witherAi(w, cancer, cancer && playerWithinAiRange(w));
        if (!cancer) {
            return;
        }
        if (w.getTarget() == null && (w.getY() <= CancerRules.WITHER_DESPAWN_Y || w.tickCount >= CancerRules.WITHER_DESPAWN_TICKS)) {
            w.discard();
        }
    }
}
