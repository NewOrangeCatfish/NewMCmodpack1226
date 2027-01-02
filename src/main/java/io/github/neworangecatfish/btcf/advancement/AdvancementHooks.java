package io.github.neworangecatfish.btcf.advancement;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.item.ToolKinds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The events that plain Forge can report without any BTW feature: inventory contents, armor equipped, deaths and kills,
 * dimension changes. The other events (see docs/advancement-events.md) are fired by the threads that own those features.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class AdvancementHooks {
    /** How often the inventory is scanned for achievement items, in ticks. */
    public static final int SCAN_INTERVAL_TICKS = 20;

    private AdvancementHooks() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && p.tickCount % SCAN_INTERVAL_TICKS == 0) {
            scanInventory(p);
        }
    }

    /**
     * Reports one stack per distinct item in the player's inventory (main, armor, offhand). Tinkers tools of one item but
     * different tool tiers count as distinct: an old flint pickaxe in an earlier slot must not hide the bronze one.
     */
    public static void scanInventory(ServerPlayer p) {
        Inventory inv = p.getInventory();
        Set<Object> seen = new HashSet<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            Tier tier = s.isEmpty() ? null : ToolKinds.stackTier(s);
            if (!s.isEmpty() && seen.add(tier == null ? s.getItem() : List.of(s.getItem(), tier))) {
                BtcfAdvancementApi.itemObtained(p, s);
            }
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getSlot().getType() == EquipmentSlot.Type.ARMOR
                && !e.getTo().isEmpty()) {
            BtcfAdvancementApi.fire(p, "equip_armor", BtcfAdvancementApi.facts("slot", e.getSlot().getName()), e.getTo());
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent e) {
        DamageSource src = e.getSource();
        if (e.getEntity() instanceof ServerPlayer p) {
            String type = src.typeHolder().unwrapKey().map(k -> k.location().toString()).orElse("unknown");
            BtcfAdvancementApi.fire(p, "player_death", BtcfAdvancementApi.facts("source", type));
        }
        Entity killer = src.getEntity();
        if (killer instanceof ServerPlayer kp && killer != e.getEntity()) {
            var id = ForgeRegistries.ENTITY_TYPES.getKey(e.getEntity().getType());
            BtcfAdvancementApi.fire(kp, "entity_killed", BtcfAdvancementApi.facts("entity", String.valueOf(id)),
                    kp.getMainHandItem());
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            BtcfAdvancementApi.fire(p, "dimension_travel", BtcfAdvancementApi.facts("dimension", e.getTo().location().toString()));
        }
    }
}
