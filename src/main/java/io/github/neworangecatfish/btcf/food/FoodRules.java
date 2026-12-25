package io.github.neworangecatfish.btcf.food;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.food.FoodTable;
import io.github.neworangecatfish.btcf.player.BtcfFoodData;
import java.lang.reflect.Field;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

/**
 * BTW food rules glue: puts the BTW food values on every food in {@link FoodTable} (BTW's own and the
 * vanilla foods BTW redefines), refuses eating and drinking milk while the Hunger effect is active, and
 * eats cake the BTW way (4 points per slice, 6 slices). The points themselves are applied by
 * {@link BtcfFoodData#eat(Item, ItemStack)}.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class FoodRules {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** BTW's BucketItemDrinkable (milk, chocolate milk) also refuses while the Hunger effect is active. */
    private static final Set<String> DRINKS = Set.of("minecraft:milk_bucket", "btcf:milk_chocolate_bucket");

    private FoodRules() {
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void onCommonSetup(FMLCommonSetupEvent e) {
            e.enqueueWork(FoodRules::applyFoodProperties);
        }
    }

    /** The BTW value of an item, or null when the table has none. */
    public static FoodTable.Food lookup(Item item) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        return key == null ? null : FoodTable.get().food(key.toString());
    }

    private static Field foodPropertiesField;

    /** Replaces {@code Item.foodProperties} of every item in the table. Returns how many items changed. */
    public static int applyFoodProperties() {
        int changed = 0;
        int missing = 0;
        try {
            if (foodPropertiesField == null) {
                for (Field f : Item.class.getDeclaredFields()) {
                    if (f.getType() == FoodProperties.class) {
                        f.setAccessible(true);
                        foodPropertiesField = f;
                    }
                }
            }
            if (foodPropertiesField == null) {
                throw new IllegalStateException("Item has no FoodProperties field");
            }
            for (var e : FoodTable.get().all().entrySet()) {
                ResourceLocation id = new ResourceLocation(e.getKey());
                if (!ForgeRegistries.ITEMS.containsKey(id)) {
                    missing++;
                    continue;
                }
                Item item = ForgeRegistries.ITEMS.getValue(id);
                foodPropertiesField.set(item, properties(e.getValue()));
                changed++;
            }
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("cannot set food properties", ex);
        }
        LOGGER.info("btcf food: {} items carry BTW food values, {} not registered yet", changed, missing);
        return changed;
    }

    static FoodProperties properties(FoodTable.Food f) {
        FoodProperties.Builder b = new FoodProperties.Builder().nutrition(f.vanillaNutrition()).saturationMod(f.saturation());
        if (f.meat()) {
            b.meat();
        }
        if (f.alwaysEdible()) {
            b.alwaysEat();
        }
        for (FoodTable.Effect e : f.effects()) {
            MobEffect effect = mobEffect(e.effect());
            if (effect != null) {
                b.effect(() -> new MobEffectInstance(effect, e.ticks(), e.amplifier()), e.chance());
            }
        }
        return b.build();
    }

    private static MobEffect mobEffect(String name) {
        return switch (name) {
            case "hunger" -> MobEffects.HUNGER;
            case "poison" -> MobEffects.POISON;
            case "regeneration" -> MobEffects.REGENERATION;
            default -> null;
        };
    }

    /** BTW's canConsume and canDrink: nothing is eaten or drunk (milk) while the Hunger effect (food poisoning) is active. */
    public static boolean refusesToConsume(Player player, ItemStack stack) {
        if (!player.hasEffect(MobEffects.HUNGER)) {
            return false;
        }
        if (stack.isEdible()) {
            return true;
        }
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && DRINKS.contains(key.toString());
    }

    /** BTW BucketItemDrinkable: milk restores 6 points and 0.25 saturation, chocolate milk 9 (added as points, not times 3). */
    public static final int MILK_POINTS = 6;
    public static final int CHOCOLATE_MILK_POINTS = 9;
    public static final float DRINK_SATURATION = 0.25F;

    /** Adds BTW hunger points directly (a drinkable bucket, unlike a FoodItem, does not multiply by 3). */
    public static void drink(Player p, int points, float saturation) {
        if (p.getFoodData() instanceof BtcfFoodData bf) {
            bf.model().eat(points, saturation);
        } else {
            p.getFoodData().eat(points / 3, saturation);
        }
    }

    /** The vanilla milk bucket clears the effects by itself; BTW's BucketItemMilk also feeds (BucketItemDrinkable.onFinishUse). */
    @SubscribeEvent
    public static void drankMilk(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getItem().is(net.minecraft.world.item.Items.MILK_BUCKET)) {
            drink(p, MILK_POINTS, DRINK_SATURATION);
        }
    }

    @SubscribeEvent
    public static void start(LivingEntityUseItemEvent.Start e) {
        if (e.getEntity() instanceof Player p && refusesToConsume(p, e.getItem())) {
            e.setCanceled(true);
        }
    }

    // ---- cake ----

    @SubscribeEvent
    public static void cake(PlayerInteractEvent.RightClickBlock e) {
        BlockState state = e.getLevel().getBlockState(e.getPos());
        if (!state.is(Blocks.CAKE) || e.getItemStack().is(ItemTags.CANDLES)) {
            return;
        }
        e.setUseBlock(Event.Result.DENY);
        e.setUseItem(Event.Result.DENY);
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        eatCakeSlice(p, e.getPos(), state);
    }

    /** One slice: 4 points, saturation 4.0, always edible. The cake is gone after 6 slices. Returns false if the player cannot eat. */
    public static boolean eatCakeSlice(ServerPlayer p, BlockPos pos, BlockState state) {
        if (p.hasEffect(MobEffects.HUNGER)) {
            return false;
        }
        FoodTable.Cake cake = FoodTable.get().cake();
        if (p.getFoodData() instanceof BtcfFoodData bf) {
            bf.model().eat(cake.points(), cake.saturation());
        } else {
            p.getFoodData().eat(cake.points() / 3, cake.saturation());
        }
        p.awardStat(Stats.EAT_CAKE_SLICE);
        int eaten = state.getValue(CakeBlock.BITES) + 1;
        p.level().gameEvent(p, GameEvent.EAT, pos);
        if (eaten >= cake.slices()) {
            p.level().removeBlock(pos, false);
            p.level().gameEvent(p, GameEvent.BLOCK_DESTROY, pos);
        } else {
            p.level().setBlock(pos, state.setValue(CakeBlock.BITES, eaten), 3);
        }
        return true;
    }
}
