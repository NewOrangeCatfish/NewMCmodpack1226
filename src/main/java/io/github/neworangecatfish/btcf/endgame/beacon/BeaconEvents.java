package io.github.neworangecatfish.btcf.endgame.beacon;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.endgame.logic.BeaconRules;
import io.github.neworangecatfish.btcf.endgame.logic.BeaconRules.RespawnResult;
import java.util.ArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.entity.living.LootingLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Glue between Forge events and the beacon rules: player effects, world ambient updates, respawn, fortune and looting. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class BeaconEvents {
    private BeaconEvents() {}

    private static final String FORTUNE_BASE = "btcf_fortune_base";

    // ---- per-player effects ----

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        applyAll(p);
        restoreFortune(p);
    }

    /**
     * One update pass for a player: each effect with a cooldown fires when the world time is a multiple of 80, as in BTW.
     * (The nausea beacon poisons on multiples of 25 of that same clock, so an offset per player left some of them unpoisoned.)
     */
    public static void applyAll(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BeaconLocations loc = BeaconLocations.get(level);
        if (loc.points().isEmpty()) return;
        long t = level.getGameTime();
        for (BeaconKind kind : BeaconKind.values()) {
            if (!kind.ambient) continue;
            if (kind.hasCooldown() && t % kind.cooldownTicks() != 0) continue;
            int lv = loc.levelAt(kind, p.getBlockX(), p.getBlockZ());
            if (lv > 0) BeaconEffects.applyToPlayer(p, kind, lv);
        }
    }

    // ---- world ambient updates ----

    @SubscribeEvent
    public static void levelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)) return;
        BeaconLocations loc = BeaconLocations.get(level);
        if (loc.points().isEmpty()) return;
        for (BeaconLocations.Point p : new ArrayList<>(loc.points())) {
            if (level.isLoaded(p.pos)) BeaconEffects.ambientUpdate(level, p);
        }
    }

    /** Jungle spider repelling beacons stop natural jungle spider spawns in their square. */
    @SubscribeEvent
    public static void spawnCheck(MobSpawnEvent.FinalizeSpawn e) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(e.getEntity().getType());
        if (id == null || !id.getNamespace().equals(BtcfInfo.MOD_ID) || !id.getPath().equals("jungle_spider")) return;
        MobSpawnType t = e.getSpawnType();
        if (t != MobSpawnType.NATURAL && t != MobSpawnType.CHUNK_GENERATION) return;
        if (BeaconEffects.jungleSpiderRepelled(e.getLevel().getLevel(), e.getEntity().blockPosition())) e.setSpawnCancelled(true);
    }

    // ---- looting and fortune ----

    /** Looting level: the highest of the killer's enchantment, the looting potion and the looting beacon where the mob died. */
    @SubscribeEvent
    public static void looting(LootingLevelEvent e) {
        int bonus = 0;
        if (e.getDamageSource() != null && e.getDamageSource().getEntity() instanceof net.minecraft.world.entity.LivingEntity killer) {
            MobEffectInstance inst = killer.getEffect(EndgameRegistry.LOOTING.get());
            if (inst != null) bonus = inst.getAmplifier() + 1;
        }
        if (e.getEntity().level() instanceof ServerLevel sl) {
            bonus = Math.max(bonus, BeaconLocations.get(sl).levelAt(BeaconKind.LOOTING, e.getEntity().getBlockX(), e.getEntity().getBlockZ()));
        }
        if (bonus > e.getLootingLevel()) e.setLootingLevel(bonus); // BTW: the highest of enchantment, potion and beacon
    }

    /**
     * Fortune potion: while a player with the effect breaks a block, the held tool carries at least the potion's Fortune
     * level. The loot is rolled right after this event; the tool gets its own level back at the end of the player tick.
     */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGH)
    public static void fortune(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p)) return;
        MobEffectInstance inst = p.getEffect(EndgameRegistry.FORTUNE.get());
        if (inst == null) return;
        ItemStack tool = p.getMainHandItem();
        if (tool.isEmpty() || tool.getTag() != null && tool.getTag().contains(FORTUNE_BASE)) return;
        if (EnchantmentHelper.getTagEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0) return;
        int base = EnchantmentHelper.getTagEnchantmentLevel(Enchantments.BLOCK_FORTUNE, tool);
        int potion = inst.getAmplifier() + 1;
        if (potion <= base) return; // BTW: the higher of the two counts, they do not add
        setFortune(tool, potion);
        tool.getOrCreateTag().putInt(FORTUNE_BASE, base);
    }

    private static void setFortune(ItemStack tool, int level) {
        var map = EnchantmentHelper.getEnchantments(tool);
        if (level > 0) map.put(Enchantments.BLOCK_FORTUNE, level); else map.remove(Enchantments.BLOCK_FORTUNE);
        EnchantmentHelper.setEnchantments(map, tool);
        if (map.isEmpty() && tool.getTag() != null) tool.getTag().remove("Enchantments");
    }

    private static void restoreFortune(ServerPlayer p) {
        for (ItemStack s : p.getInventory().items) restore(s);
        for (ItemStack s : p.getInventory().offhand) restore(s);
    }

    private static void restore(ItemStack s) {
        if (s.isEmpty() || s.getTag() == null || !s.getTag().contains(FORTUNE_BASE)) return;
        int base = s.getTag().getInt(FORTUNE_BASE);
        s.getTag().remove(FORTUNE_BASE);
        setFortune(s, base);
        if (s.getTag().isEmpty()) s.setTag(null);
    }

    // ---- respawn beacon ----

    /** Runs before the death drops so {@link #hasWorkingBeacon} sees where the player died. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) RespawnBeacons.recordDeath(p, p.serverLevel());
    }

    /** True when the player is bound to a spawn anchor that would pull them back from where they stand. */
    public static boolean hasWorkingBeacon(ServerPlayer p) {
        return RespawnBeacons.validate(p, null) == BeaconRules.RespawnResult.VALID;
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone e) {
        RespawnBeacons.copy(e.getOriginal(), e.getEntity());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.isEndConquered() || !(e.getEntity() instanceof ServerPlayer p)) return;
        RespawnResult r = RespawnBeacons.respawnAtBeacon(p);
        if (r == RespawnResult.VALID || RespawnBeacons.binding(p) == null) return;
        p.sendSystemMessage(Component.translatable("block.btcf.beacon.respawn." + r.name().toLowerCase()));
        // BTW: only an obstructed beacon keeps the binding
        if (r != RespawnResult.OBSTRUCTED) {
            RespawnBeacons.clear(p);
            p.sendSystemMessage(Component.translatable("block.btcf.beacon.playerUnbound"));
        }
    }

    /** BTW dropMysteryMeat: a player counts as bound while the beacon stands, even out of its range (the drops are rotten flesh). */
    public static boolean boundToBeacon(ServerPlayer p) {
        return RespawnBeacons.validate(p, null) != BeaconRules.RespawnResult.MISSING;
    }

    public static int rangeOf(int level) {
        return BeaconRules.RANGE_PER_LEVEL[Math.min(level, BeaconRules.MAX_LEVEL)];
    }
}
