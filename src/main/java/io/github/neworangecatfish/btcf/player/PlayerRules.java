package io.github.neworangecatfish.btcf.player;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.gloom.GloomModel;
import io.github.neworangecatfish.btcf.core.hud.HungerBar;
import io.github.neworangecatfish.btcf.core.hunger.ExhaustionRules;
import io.github.neworangecatfish.btcf.core.status.StatusCategory;
import io.github.neworangecatfish.btcf.core.status.StatusCombiner;
import io.github.neworangecatfish.btcf.core.status.StatusEffectDef;
import io.github.neworangecatfish.btcf.core.status.StatusLadders;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.net.BtcfNetwork;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * Event glue for the M1 player rules: swaps in {@link BtcfFoodData}, runs gloom, evaluates the four
 * status ladders each tick and applies them (movement and attack as attribute modifiers, sprint and jump
 * blocks, mining speed, nausea and blindness).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class PlayerRules {
    public static final ResourceKey<DamageType> GLOOM_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(BtcfInfo.MOD_ID, "gloom"));

    private static final UUID MOVE_ID = UUID.fromString("5b2f4c7e-1a0d-4e0a-9a54-6a2d9d3c1b01");
    private static final UUID ATTACK_ID = UUID.fromString("5b2f4c7e-1a0d-4e0a-9a54-6a2d9d3c1b02");
    private static final int POTION_REFRESH_TICKS = 40;
    private static final int POTION_DURATION = 80;

    private static Field foodDataField;

    // ---- capability ----

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void registerCaps(RegisterCapabilitiesEvent e) {
            e.register(BtcfPlayerData.class);
        }
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> e) {
        if (e.getObject() instanceof Player) {
            BtcfPlayerData.Provider p = new BtcfPlayerData.Provider();
            e.addCapability(BtcfPlayerData.KEY, p);
            // No invalidate listener: Forge revives a dead player's caps for PlayerEvent.Clone, but a LazyOptional
            // that was invalidated on removal never comes back, so the copy below would find nothing.
        }
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone e) {
        e.getOriginal().reviveCaps();
        try {
            BtcfPlayerData oldD = BtcfPlayerData.get(e.getOriginal());
            BtcfPlayerData newD = BtcfPlayerData.get(e.getEntity());
            if (oldD == null || newD == null) {
                return;
            }
            newD.copySpawnFrom(oldD);
            newD.copyGuideFrom(oldD);
            if (e.isWasDeath()) {
                newD.foodAtDeath = oldD.hunger.food();
            } else {
                newD.copyBodyFrom(oldD);
            }
        } finally {
            e.getOriginal().invalidateCaps();
        }
    }

    // ---- food data swap ----

    /** Replaces the player's FoodData with {@link BtcfFoodData} (server side only; clients keep the vanilla one). */
    public static void installFoodData(Player player) {
        if (player.level().isClientSide) {
            return;
        }
        BtcfPlayerData d = BtcfPlayerData.get(player);
        if (d == null) {
            return;
        }
        // A FoodData carried over by ServerPlayer.restoreFrom (End exit) still points at the old player's data.
        if (player.getFoodData() instanceof BtcfFoodData bf && bf.model() == d.hunger) {
            return;
        }
        if (!d.hungerInitialized) {
            FoodData old = player.getFoodData();
            // A save without our data: vanilla food times 3, saturation 0 (BTW's own conversion rule).
            d.hunger.restore(old.getFoodLevel() * 3, 0f, old.getExhaustionLevel(), 0, 0);
            d.hungerInitialized = true;
        }
        try {
            if (foodDataField == null) {
                foodDataField = ObfuscationReflectionHelper.findField(Player.class, "f_36097_"); // foodData
            }
            foodDataField.set(player, new BtcfFoodData(d));
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("cannot install BtcfFoodData", ex);
        }
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            installFoodData(p);
        }
    }

    // ---- per-tick rules ----

    /** One tick of gloom. Nightmare Mode adds 5 to the counter first, so it builds six times as fast. */
    public static GloomModel.Result gloomTick(GloomModel gloom, boolean inGloom, double biteRoll) {
        GloomModel.Result result = gloom.tick(inGloom, biteRoll);
        if (inGloom && io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()) {
            gloom.addCounter(io.github.neworangecatfish.btcf.core.nightmare.NightmareRules.GLOOM_EXTRA_COUNTER);
        }
        return result;
    }

    public static DamageSource gloomSource(Level level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(GLOOM_DAMAGE));
    }

    /** The dark test: light level 0 at both the feet and the head block, daylight and the moon counted. */
    public static boolean isInGloom(Player p, DifficultyMode mode) {
        if (p.getAbilities().invulnerable || p.isSpectator()) {
            return false;
        }
        if (io.github.neworangecatfish.btcf.lamp.GloomLampWards.covers(p.level(), p.getX(), p.getEyeY() - 0.5, p.getZ())) {
            return false; // a lit Gloom Lamp's ward holds off gloom, whatever the light level
        }
        if (io.github.neworangecatfish.btcf.mea.MeaState.enabled() && io.github.neworangecatfish.btcf.mea.MeaSenses.nearEnd(p)) {
            return true; // Mobs Enhancement Addon: End creatures bring gloom, also to players with night vision
        }
        if (p.hasEffect(MobEffects.NIGHT_VISION)) {
            return false;
        }
        boolean nightmareEnd = io.github.neworangecatfish.btcf.core.nightmare.NightmareRules.endGloom(
                io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled(), p.level().dimension() == Level.END,
                io.github.neworangecatfish.btcf.endgame.SoulforgedArmor.wearingEnderSpectacles(p));
        if (p.level().dimension() == Level.END && io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() && !nightmareEnd) {
            return false; // Nightmare Mode: Ender Spectacles show the End
        }
        if (!nightmareEnd && p.level().dimension() != Level.OVERWORLD && !mode.getBool(DifficultyMode.SHOULD_NETHER_HAVE_GLOOM)) {
            return false;
        }
        BlockPos feet = p.blockPosition();
        if (io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()
                && p.level().dimension() == Level.OVERWORLD
                && io.github.neworangecatfish.btcf.core.nightmare.NightmareRules.isGloomNight(
                        io.github.neworangecatfish.btcf.nightmare.NightmareState.stage(), p.level().getDayTime(), p.level().getMoonPhase(),
                        io.github.neworangecatfish.btcf.nightmare.NightmareState.bloodMoon())) {
            // Nightmare Mode: a gloom night counts only light from blocks, the sky gives none
            net.minecraft.world.level.LightLayer block = net.minecraft.world.level.LightLayer.BLOCK;
            return Math.max(p.level().getBrightness(block, feet), p.level().getBrightness(block, feet.above())) == 0;
        }
        // BTW counts the moon: a clear new moon night takes all of the sky light away
        int darken = GloomModel.skyDarkening(p.level().getTimeOfDay(1.0F), p.level().getDayTime(),
                p.level().getRainLevel(1.0F), p.level().getThunderLevel(1.0F),
                p.level().dimension() == Level.OVERWORLD && io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()
                        && io.github.neworangecatfish.btcf.nightmare.NightmareState.eclipse());
        int light = Math.max(p.level().getMaxLocalRawBrightness(feet, darken), p.level().getMaxLocalRawBrightness(feet.above(), darken));
        return light == 0;
    }

    /** A portal gives the client a new player that knows no statuses, so they have to be sent again. */
    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        BtcfPlayerData d = BtcfPlayerData.get(e.getEntity());
        if (d != null) {
            d.sentFatSteps = -1;
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Player p = e.player;
        BtcfPlayerData d = BtcfPlayerData.get(p);
        if (d == null) {
            return;
        }
        if (p.level().isClientSide) {
            // The client blocks sprinting from the synced levels, and slows swimming: its own movement is the one that counts.
            StatusCombiner own = StatusCombiner.combine(d.levels);
            if (own.noSprint() && p.isSprinting()) {
                p.setSprinting(false);
            }
            // BTW multiplies the sideways speed in water by the movement factor every tick, on top of the water's own drag.
            if (own.movement() < 1.0F && p.isInWater() && !p.getAbilities().flying && !p.isPassenger()) {
                Vec3 m = p.getDeltaMovement();
                p.setDeltaMovement(m.x * own.movement(), m.y, m.z * own.movement());
            }
            return;
        }
        if (!(p instanceof ServerPlayer sp)) {
            return; // GameTest mock players are plain Players
        }
        DifficultyMode mode = DifficultyData.current(sp.getServer());
        boolean creative = p.getAbilities().invulnerable;

        // food poisoning drains five times as fast as vanilla's Hunger effect
        MobEffectInstance poisoned = p.getEffect(MobEffects.HUNGER);
        if (poisoned != null) {
            p.causeFoodExhaustion(ExhaustionRules.hungerEffectExtra(poisoned.getAmplifier()));
        }

        // gloom
        boolean inGloom = isInGloom(p, mode);
        GloomModel.Result g = gloomTick(d.gloom, inGloom, p.getRandom().nextDouble());
        if (inGloom && io.github.neworangecatfish.btcf.mea.MeaState.enabled() && io.github.neworangecatfish.btcf.mea.MeaSenses.nearEnd(p)) {
            d.gloom.addCounter(io.github.neworangecatfish.btcf.core.mea.MeaRules.GLOOM_EXTRA_COUNTER);
        }
        if (g.nausea()) {
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, GloomModel.NAUSEA_DURATION, 0, false, false, false));
        }
        if (g.bite() && p.isAlive()) {
            p.hurt(gloomSource(p.level()), 1.0f);
            io.github.neworangecatfish.btcf.fx.BtcfFx.play(p.level(), io.github.neworangecatfish.btcf.fx.BtcfFx.GLOOM_BITES, p.getX(), p.getY(), p.getZ(), 0);
        }

        // ladders
        int offset = mode.getInt(DifficultyMode.STATUS_EFFECT_OFFSET);
        int gap = mode.getInt(DifficultyMode.STATUS_EFFECT_GAP);
        int[] now = new int[4];
        now[StatusCategory.GLOOM.ordinal()] = d.gloom.level();
        now[StatusCategory.HUNGER.ordinal()] = StatusLadders.hungerLevel(d.hunger.food(), offset, gap, creative);
        now[StatusCategory.HEALTH.ordinal()] = StatusLadders.healthLevel(p.getHealth(), offset, gap, creative);
        now[StatusCategory.FAT.ordinal()] = StatusLadders.fatLevel(d.hunger.saturation(), offset, gap, creative);
        if (io.github.neworangecatfish.btcf.nightmare.NightmareToggles.nite()
                || io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() && io.github.neworangecatfish.btcf.nightmare.NightmareState.noHit()) {
            // NITE and NoHit: no hunger or health penalties (Peckish to Starving, Hurt to Dying), the pools are small by design
            now[StatusCategory.HUNGER.ordinal()] = 0;
            now[StatusCategory.HEALTH.ordinal()] = 0;
        }
        boolean changed = !Arrays.equals(now, d.levels);
        boolean fatChanged = now[StatusCategory.FAT.ordinal()] != d.levels[StatusCategory.FAT.ordinal()];
        System.arraycopy(now, 0, d.levels, 0, 4);
        // The hunger bar draws food and fat finer than the levels and finer than the vanilla health packet carries them.
        int fatSteps = HungerBar.fatSteps(d.hunger.saturation());
        int barFood = d.hunger.barPoints();
        boolean barChanged = fatSteps != d.sentFatSteps || barFood != d.sentBarFood;
        d.sentFatSteps = fatSteps;
        d.sentBarFood = barFood;

        StatusCombiner c = StatusCombiner.combine(now);
        setModifier(p.getAttribute(Attributes.MOVEMENT_SPEED), MOVE_ID, "btcf_status_movement", c.movement());
        setModifier(p.getAttribute(Attributes.ATTACK_DAMAGE), ATTACK_ID, "btcf_status_attack", c.attack());
        if (c.noSprint() && p.isSprinting()) {
            p.setSprinting(false);
        }
        if (p.tickCount % POTION_REFRESH_TICKS == 0) {
            for (StatusCategory cat : StatusCategory.values()) {
                StatusEffectDef def = StatusLadders.def(cat, now[cat.ordinal()]);
                if (def != null && def.potion() != null) {
                    var effect = switch (def.potion()) {
                        case "nausea" -> MobEffects.CONFUSION;
                        case "blindness" -> MobEffects.BLINDNESS;
                        default -> null;
                    };
                    if (effect != null) {
                        p.addEffect(new MobEffectInstance(effect, POTION_DURATION, 0, false, false, false));
                    }
                }
            }
        }
        if (changed || barChanged || p.tickCount % 200 == 0) {
            BtcfNetwork.sendStatus(sp, now, fatSteps, barFood);
        }
        if (p.tickCount % 100 == 1) {
            BtcfNetwork.sendMode(sp, io.github.neworangecatfish.btcf.core.difficulty.ModeSnapshot.of(mode));
            BtcfNetwork.sendHud(sp, io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled(),
                    io.github.neworangecatfish.btcf.nightmare.NightmareState.stage().progress(),
                    io.github.neworangecatfish.btcf.nightmare.NightmareState.bloodMoon(),
                    io.github.neworangecatfish.btcf.spawn.HardmodeCountdown.daysLeft(sp.server),
                    io.github.neworangecatfish.btcf.nightmare.NightmareState.hell(),
                    io.github.neworangecatfish.btcf.nightmare.NightmareToggles.modeMask(),
                    io.github.neworangecatfish.btcf.nightmare.NightmareState.eclipse(),
                    sp.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAY_TIME)));
        }
        if (fatChanged || p.tickCount % 200 == 0) {
            BtcfNetwork.sendFat(sp, now[StatusCategory.FAT.ordinal()]);
        }
    }

    /** A player who comes into range of another sees the fat torso at once. */
    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer watcher && e.getTarget() instanceof ServerPlayer target) {
            BtcfPlayerData td = BtcfPlayerData.get(target);
            if (td != null) {
                BtcfNetwork.sendFatTo(watcher, target, td.levels[StatusCategory.FAT.ordinal()]);
            }
        }
    }

    private static void setModifier(AttributeInstance inst, UUID id, String name, float multiplier) {
        if (inst == null) {
            return;
        }
        AttributeModifier existing = inst.getModifier(id);
        double amount = multiplier - 1.0;
        if (Math.abs(amount) < 1e-6) {
            if (existing != null) {
                inst.removeModifier(id);
            }
            return;
        }
        if (existing != null && Math.abs(existing.getAmount() - amount) < 1e-6) {
            return;
        }
        if (existing != null) {
            inst.removeModifier(id);
        }
        inst.addTransientModifier(new AttributeModifier(id, name, amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    // ---- mining speed, jumping and exhaustion costs ----

    /** BTW: armor-affected damage costs 0.3 exhaustion, three times vanilla's. Other mods' damage types scale alike. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damaged(LivingDamageEvent e) {
        if (e.getEntity() instanceof Player p && !p.level().isClientSide && e.getAmount() > 0f) {
            p.causeFoodExhaustion(ExhaustionRules.damageExtra(e.getSource().getFoodExhaustion()));
        }
    }

    @SubscribeEvent
    public static void breakSpeed(PlayerEvent.BreakSpeed e) {
        BtcfPlayerData d = BtcfPlayerData.get(e.getEntity());
        if (d != null) {
            e.setNewSpeed(e.getNewSpeed() * StatusCombiner.combine(d.levels).mining());
        }
    }

    @SubscribeEvent
    public static void jump(LivingEvent.LivingJumpEvent e) {
        if (!(e.getEntity() instanceof Player p)) {
            return;
        }
        BtcfPlayerData d = BtcfPlayerData.get(p);
        if (d == null) {
            return;
        }
        if (StatusCombiner.combine(d.levels).noJump()) {
            Vec3 m = p.getDeltaMovement();
            p.setDeltaMovement(m.x, 0.0, m.z);
            return;
        }
        if (!p.level().isClientSide) {
            // BTW charges 0.2 (1.0 sprinting), Nightmare Mode less, times the mode's intensive-action multiplier; vanilla 1.20.1 charges 0.05 (0.2).
            DifficultyMode mode = DifficultyData.current(p.getServer());
            double mult = mode.getDouble(DifficultyMode.HUNGER_INTENSIVE_ACTION_COST_MULTIPLIER);
            float btw = (float) (io.github.neworangecatfish.btcf.nightmare.NightmareActionCosts.jump(p.isSprinting()) * mult);
            float vanilla = p.isSprinting() ? 0.2f : 0.05f;
            p.causeFoodExhaustion(btw - vanilla); // through the player so the armor hunger cost multiplies it
        }
    }

    @SubscribeEvent
    public static void harvest(BlockEvent.BreakEvent e) {
        // BTW default 0.025 per harvested block; vanilla 1.20.1 charges 0.005 itself.
        // BTW axes cut zero-hardness plants for free.
        boolean freeCut = e.getPlayer().getMainHandItem().getItem() instanceof AxeItem
                && e.getState().getDestroySpeed(e.getLevel(), e.getPos()) == 0f;
        if (!e.getPlayer().level().isClientSide && !freeCut) {
            e.getPlayer().causeFoodExhaustion(0.025f - 0.005f);
        }
    }

    private PlayerRules() {}
}
