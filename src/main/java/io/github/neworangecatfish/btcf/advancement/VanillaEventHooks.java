package io.github.neworangecatfish.btcf.advancement;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * More advancement events that plain vanilla entities can report (no BTW feature needed): eating, dragon death,
 * curing a zombie villager, building a wither, interacting with an entity. Wired by the dev-health thread.
 * `fully_possessed` comes from the End Game possession (level 2).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class VanillaEventHooks {
    /** Players within this many blocks of a freshly built wither count as having summoned it. */
    public static final double WITHER_CREDIT_RADIUS = 64.0;

    private VanillaEventHooks() {}

    @SubscribeEvent
    public static void onItemEaten(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getItem().isEdible()) {
            BtcfAdvancementApi.fire(p, "item_eaten", BtcfAdvancementApi.facts(), e.getItem().copy());
        }
    }

    /** Crafting a baited fishing rod (recipe type btcf:fishing_rod_baiting) counts as baiting the rod. */
    @SubscribeEvent
    public static void onItemCrafted(net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && isBaitedRod(e.getCrafting())) {
            BtcfAdvancementApi.fire(p, "bait_fishing_rod");
        }
    }

    public static boolean isBaitedRod(ItemStack stack) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().equals(BtcfInfo.MOD_ID) && id.getPath().equals("baited_fishing_rod");
    }

    @SubscribeEvent
    public static void onDragonDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof EnderDragon d && d.level() instanceof ServerLevel level) {
            for (ServerPlayer p : level.players()) {
                dragonKilled(p);
            }
        }
    }

    /** The dragon died: BTW awards it to everybody in the End. */
    public static void dragonKilled(ServerPlayer p) {
        BtcfAdvancementApi.fire(p, "ender_dragon_killed");
    }

    @SubscribeEvent
    public static void onZombieVillagerCured(LivingConversionEvent.Post e) {
        if (e.getEntity() instanceof ZombieVillager zv && e.getOutcome() instanceof Villager && zv.level() instanceof ServerLevel level) {
            CompoundTag tag = new CompoundTag();
            zv.addAdditionalSaveData(tag);
            if (tag.hasUUID("ConversionPlayer")) {
                UUID starter = tag.getUUID("ConversionPlayer");
                if (level.getPlayerByUUID(starter) instanceof ServerPlayer p) {
                    BtcfAdvancementApi.fire(p, "cure_villager");
                }
            }
        }
    }

    @SubscribeEvent
    public static void onWitherBuilt(EntityJoinLevelEvent e) {
        if (e.getEntity() instanceof WitherBoss w && !(w instanceof io.github.neworangecatfish.btcf.underworld.mob.AwakenedWither)
                && !e.loadedFromDisk() && e.getLevel() instanceof ServerLevel level) {
            for (ServerPlayer p : level.getPlayers(pl -> pl.distanceToSqr(w) <= WITHER_CREDIT_RADIUS * WITHER_CREDIT_RADIUS)) {
                BtcfAdvancementApi.fire(p, "summon_wither");
            }
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Entity target = e.getTarget();
            var id = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
            String sheared = target instanceof Sheep s ? String.valueOf(s.isSheared()) : "false";
            ItemStack held = p.getItemInHand(e.getHand());
            String fully = target instanceof net.minecraft.world.entity.Mob m
                    && io.github.neworangecatfish.btcf.endgame.soul.Possession.isFullyPossessed(m) ? "true" : "false";
            BtcfAdvancementApi.fire(p, "entity_interacted",
                    BtcfAdvancementApi.facts("entity", String.valueOf(id), "sheared", sheared, "fully_possessed", fully), held);
        }
    }
}
