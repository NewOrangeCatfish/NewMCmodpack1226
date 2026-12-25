package io.github.neworangecatfish.btcf.underworld;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** What the Underworld's creatures carry, which depends on the land they die in. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class UnderworldDrops {
    private UnderworldDrops() {
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob.level().isClientSide || mob.level().dimension() != UnderworldTravel.UNDERWORLD) {
            return;
        }
        add(event, mob.level().getBiome(mob.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse(""));
    }

    /** The drops for a death in the named Underworld biome. */
    public static void add(LivingDropsEvent event, String biome) {
        LivingEntity mob = event.getEntity();
        int looting = event.getLootingLevel();
        if (mob instanceof Spider) {
            if (biome.equals("underworld_flower_fields")) {
                chance(event, io.github.neworangecatfish.btcf.underworld.mob.UnderworldMobs.BLOOM_POLLEN.get(), Math.max(2, 5 - looting));
            }
            if (biome.equals("underworld_blightlands")) {
                chance(event, UnderworldBlocks.UNDERWEB_THREAD.get(), Math.max(1, 3 - looting));
            }
        } else if (mob instanceof Skeleton && biome.equals("underworld_highlands")) {
            chance(event, UnderworldBlocks.BRITTLE_BONE.get(), Math.max(1, 3 - looting));
        } else if (mob instanceof Creeper && biome.equals("underworld_underhell")) {
            chance(event, UnderworldBlocks.BLAST_DUST.get(), Math.max(1, 3 - looting));
            chance(event, UnderworldBlocks.CINDER_RESIN.get(), Math.max(2, 5 - looting));
        }
        var id = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        if (id != null && id.toString().equals("btcf:mush_worm") && event.isRecentlyHit()) {
            chance(event, UnderworldBlocks.LUCID_FRUIT.get(), Math.max(3, 10 - looting * 2));
        }
    }

    private static void chance(LivingDropsEvent event, Item item, int oneIn) {
        LivingEntity mob = event.getEntity();
        if (mob.getRandom().nextInt(oneIn) == 0) {
            event.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), new ItemStack(item)));
        }
    }
}
