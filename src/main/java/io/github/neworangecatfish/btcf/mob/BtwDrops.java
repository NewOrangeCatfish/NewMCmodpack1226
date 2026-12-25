package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.ai.SpiderWebGoal;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW drops that depend on the mob's state, which the data rules cannot say: sheep give wool pieces, skeletons rotten
 * arrows, witches their own three things, and a spider gives string only while it still has its web.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class BtwDrops {
    private BtwDrops() {}

    public static Item woolPiece(DyeColor color) {
        return BtcfItems.get(color.getName() + "_wool_piece");
    }

    /** BTW: shearing gives 1 to 2 wool pieces, one more possible per looting level. */
    public static int shearCount(java.util.function.IntUnaryOperator rng, int looting) {
        return 1 + rng.applyAsInt(2 + Math.max(0, looting));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide() || e.isBaby()) return;
        boolean loot = e.level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
        int looting = event.getLootingLevel();
        if (e instanceof Sheep sheep) {
            event.getDrops().removeIf(d -> d.getItem().is(ItemTags.WOOL));
            boolean fed = sheep.getCapability(HungerCap.CAPABILITY).map(c -> c.hunger.isFullyFed()).orElse(true);
            if (loot && !sheep.isSheared() && fed) add(event, new ItemStack(woolPiece(sheep.getColor())));
        } else if (e.getType() == EntityType.SKELETON) {
            event.getDrops().removeIf(d -> d.getItem().is(Items.ARROW));
            if (loot && e.getMainHandItem().is(Items.BOW) && e.level().dimension() != Level.NETHER) {
                int n = e.getRandom().nextInt(3 + looting);
                if (n > 0) add(event, new ItemStack(BtcfItems.get("rotten_arrow"), n));
            }
        } else if (e.getType() == EntityType.WITCH) {
            event.getDrops().removeIf(d -> d.getItem().is(Items.GLOWSTONE_DUST) || d.getItem().is(Items.SUGAR)
                    || d.getItem().is(Items.REDSTONE) || d.getItem().is(Items.SPIDER_EYE) || d.getItem().is(Items.GLASS_BOTTLE)
                    || d.getItem().is(Items.GUNPOWDER) || d.getItem().is(Items.STICK));
            if (loot) witchDrops(e.getRandom()::nextInt, looting).forEach(s -> add(event, s));
        } else if (e instanceof Spider spider && (e.getType() == EntityType.SPIDER || e.getType() == EntityType.CAVE_SPIDER)) {
            if (spider.getPersistentData().contains(SpiderWebGoal.TAG) && !SpiderWebGoal.hasWeb(spider)) {
                event.getDrops().removeIf(d -> d.getItem().is(Items.STRING));
            }
        }
    }

    /** BTW witch: one to three rolls, each 0 to 2 (plus up to the looting level) of a wart, a glass bottle or a stick. */
    public static List<ItemStack> witchDrops(java.util.function.IntUnaryOperator rng, int looting) {
        Item[] pool = {BtcfItems.get("witch_wart"), Items.GLASS_BOTTLE, Items.STICK};
        List<ItemStack> out = new java.util.ArrayList<>();
        int rolls = rng.applyAsInt(3) + 1;
        for (int i = 0; i < rolls; i++) {
            Item item = pool[rng.applyAsInt(pool.length)];
            int n = rng.applyAsInt(3) + (looting > 0 ? rng.applyAsInt(looting + 1) : 0);
            if (n > 0) out.add(new ItemStack(item, n));
        }
        return out;
    }

    private static void add(LivingDropsEvent event, ItemStack stack) {
        LivingEntity e = event.getEntity();
        ItemEntity item = new ItemEntity(e.level(), e.getX(), e.getY(), e.getZ(), stack);
        item.setDefaultPickUpDelay();
        event.getDrops().add(item);
    }
}
