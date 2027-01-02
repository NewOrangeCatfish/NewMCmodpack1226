package io.github.neworangecatfish.btcf.underworld;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.net.BtcfNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The mind in the Underworld (Nightmare Mode's unfinished sanity rules, elmi2305, MIT; new code). It wears away in the dark,
 * in the depths, in the worse places and near enemies; a soul torch holds most of the dark off. Near the bottom it hurts.
 * Killing things and the lucid foods give it back, and it returns slowly on its own outside the Underworld.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class UnderworldSanity {
    public static final double BASE = 2000.0;
    public static final double PER_LEVEL = 500.0;
    public static final int MAX_LEVEL = 2;
    public static final double DANGER = 0.10;
    private static final double ENEMY_REACH = 16.0;
    private static final int TORCH_REACH = 8;

    private static final String VALUE = "btcf_sanity";
    private static final String COOLDOWN = "btcf_sanity_cooldown";
    private static final String LEVEL = "btcf_sanity_level";
    private static final String WINDOW = "btcf_sanity_window";
    private static final String WINDOW_POINTS = "btcf_sanity_window_points";

    public static final ResourceKey<DamageType> INSANITY = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(BtcfInfo.MOD_ID, "insanity"));

    private static final Map<Player, double[]> DRAIN = new WeakHashMap<>();

    private UnderworldSanity() {
    }

    /** The hearts are for good: they stay through death, unlike what is left of the mind itself. */
    private static CompoundTag kept(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static int level(Player player) {
        return Mth.clamp(kept(player).getInt(LEVEL), 0, MAX_LEVEL);
    }

    public static void setLevel(Player player, int level) {
        kept(player).putInt(LEVEL, Mth.clamp(level, 0, MAX_LEVEL));
    }

    public static double capacity(Player player) {
        return BASE + level(player) * PER_LEVEL;
    }

    public static double get(Player player) {
        CompoundTag data = player.getPersistentData();
        return data.contains(VALUE) ? Mth.clamp(data.getDouble(VALUE), 0.0, capacity(player)) : capacity(player);
    }

    public static double share(Player player) {
        return get(player) / capacity(player);
    }

    public static void set(Player player, double value) {
        player.getPersistentData().putDouble(VALUE, Mth.clamp(value, 0.0, capacity(player)));
    }

    public static void restore(Player player, double points) {
        set(player, get(player) + points);
    }

    public static boolean ready(Player player) {
        return player.level().getGameTime() >= player.getPersistentData().getLong(COOLDOWN);
    }

    public static void startCooldown(Player player) {
        player.getPersistentData().putLong(COOLDOWN, player.level().getGameTime() + SanityItems.COOLDOWN);
    }

    private static boolean safer(Player player, String biome) {
        return biome.equals("underworld_blightlands") || biome.equals("underworld_highlands");
    }

    private static String biome(Player player) {
        return player.level().getBiome(player.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("");
    }

    private static double biomePressure(String biome) {
        return switch (biome) {
            case "underworld_flower_fields" -> 3.5;
            case "underworld_blightlands" -> 0.5;
            case "underworld_highlands" -> 1.0;
            case "underworld_underhell" -> 2.0;
            case "underworld_shadow_realm" -> 3.0;
            default -> 1.0;
        };
    }

    public static boolean torchNear(Player player) {
        BlockPos at = player.blockPosition();
        int up = Math.min(TORCH_REACH, 6);
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-TORCH_REACH, -up, -TORCH_REACH), at.offset(TORCH_REACH, up, TORCH_REACH))) {
            if (p.distSqr(at) <= TORCH_REACH * TORCH_REACH) {
                var state = player.level().getBlockState(p);
                if (state.is(UnderworldBlocks.SOUL_TORCH.get()) || state.is(UnderworldBlocks.SOUL_WALL_TORCH.get())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hostile(LivingEntity mob) {
        return mob instanceof Enemy || mob instanceof Squid || mob instanceof Wolf wolf && wolf.isAngry();
    }

    private static double enemyPressure(Player player) {
        double pressure = 0.0;
        for (LivingEntity mob : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(ENEMY_REACH),
                m -> m != player && m.isAlive() && hostile(m))) {
            pressure += Mth.clamp(1.0 - player.distanceTo(mob) / ENEMY_REACH, 0.15, 1.0);
        }
        return Math.min(3.0, pressure);
    }

    /** The source's sum: dark (or what the torch leaves of it) plus depth plus place plus company, a twentieth of it a tick. */
    public static double drainPerTick(Player player) {
        String biome = biome(player);
        BlockPos eyes = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        double dark = Mth.clamp((7.0 - player.level().getMaxLocalRawBrightness(eyes)) / 7.0, 0.0, 1.0) * 2.0;
        if (torchNear(player)) {
            dark *= 0.25;
        } else if (safer(player, biome)) {
            dark *= 0.75;
        } else {
            dark = 2.0;
        }
        double depth = Mth.clamp((100.0 - player.getY()) / 52.0, 0.0, 1.0) * 2.0;
        return (dark + depth + biomePressure(biome) + enemyPressure(player)) / 20.0;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        boolean below = player.level().dimension() == UnderworldTravel.UNDERWORLD;
        if (below && !player.isCreative() && !player.isSpectator() && player.isAlive()) {
            double[] rate = DRAIN.computeIfAbsent(player, p -> new double[] {-1.0});
            if (rate[0] < 0 || player.tickCount % 10 == 0) {
                rate[0] = drainPerTick(player);
            }
            set(player, get(player) - rate[0]);
            double share = share(player);
            if (player.tickCount % 10 == 0) {
                BtcfAdvancementApi.fire(player, "nm_enter_underworld");
                if (share <= 0.0) {
                    BtcfAdvancementApi.fire(player, "nm_bottom_out_sanity");
                }
            }
            if (share <= 0.0 && player.tickCount % 20 == 0 || share < DANGER && player.tickCount % 40 == 0) {
                player.hurt(new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(INSANITY)), 1.0F);
            }
        } else if (!below) {
            DRAIN.remove(player);
            if (player.tickCount % 4 == 0 && get(player) < capacity(player)) {
                restore(player, 1.0);
            }
        }
        if (below && player.tickCount % 10 == 0) {
            BtcfNetwork.sendSanity(player, (float) share(player));
        }
    }

    /** A kill gives some back: 100 for a boss, else 25 or 10, those up to 100 in any minute. */
    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        // only a blow by hand counts, not arrows or anything else the player set off
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)
                || !event.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                || player.level().dimension() != UnderworldTravel.UNDERWORLD) {
            return;
        }
        LivingEntity dead = event.getEntity();
        if (dead instanceof WitherBoss || dead instanceof EnderDragon) {
            restore(player, 100.0);
            return;
        }
        var id = ForgeRegistries.ENTITY_TYPES.getKey(dead.getType());
        double amount = dead instanceof EnderMan || id != null && id.getNamespace().equals(BtcfInfo.MOD_ID) ? 25.0 : 10.0;
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        if (!data.contains(WINDOW) || now - data.getLong(WINDOW) >= 1200L) {
            data.putLong(WINDOW, now);
            data.putDouble(WINDOW_POINTS, 0.0);
        }
        amount = Math.min(amount, 100.0 - data.getDouble(WINDOW_POINTS));
        if (amount > 0) {
            data.putDouble(WINDOW_POINTS, data.getDouble(WINDOW_POINTS) + amount);
            restore(player, amount);
        }
    }
}
