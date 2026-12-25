package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.recipe.logic.WoolColors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * BTW "progressive crafting" items (bone carving, web untangling, sinew extracting, wicker weaving, knitting):
 * hold use, every 4 ticks the item's damage counts DOWN by 1 plus the difficulty parameter
 * ProgressiveCraftingAdditionalProgressPerTick; when it reaches 0 the held stack is replaced by the result.
 * Written new from BTW CE's ProgressiveCraftingItem (specification, CC BY 4.0). The recipes create the item with
 * damage max-1 (599, wicker weaving 299), as BTW's recipe list does.
 */
public class ProgressiveCraftingItem extends Item {
    public static final int PROGRESS_INTERVAL = 4;
    public static final String EXTRA_PROGRESS = "ProgressiveCraftingAdditionalProgressPerTick";

    /** Sounds and result of one family of items. */
    public enum Kind {
        /** web untangling, sinew extracting: result item path, slime sounds */
        SLIME(SoundEvents.SLIME_ATTACK, SoundEvents.SLIME_SQUISH_SMALL),
        WICKER(SoundEvents.GRASS_STEP, SoundEvents.GRASS_STEP),
        BONE(SoundEvents.GENERIC_EAT, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR),
        KNIT(SoundEvents.WOOD_STEP, SoundEvents.WOOL_STEP);

        final SoundEvent tick;
        final SoundEvent finish;

        Kind(SoundEvent tick, SoundEvent finish) {
            this.tick = tick;
            this.finish = finish;
        }
    }

    private final Kind kind;
    private final String resultPath;

    public ProgressiveCraftingItem(Properties properties, Kind kind, String resultPath) {
        super(properties);
        this.kind = kind;
        this.resultPath = resultPath;
    }

    /** The new damage after one progress step; 0 or less means finished. */
    public static int nextDamage(int damage, int extraProgress) {
        return damage - (1 + extraProgress);
    }

    /** Number of progress steps (every 4 ticks) from a starting damage to done, at the given extra progress. */
    public static int stepsToFinish(int startDamage, int extraProgress) {
        int steps = 0;
        int d = startDamage;
        while (d > 0) {
            d = nextDamage(d, extraProgress);
            steps++;
        }
        return Math.max(steps, 1);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (remaining % PROGRESS_INTERVAL != 0) return;
        level.playSound(null, entity.blockPosition(), kind.tick, SoundSource.PLAYERS, 0.25F,
                0.9F + level.random.nextFloat() * 0.2F);
        if (level.isClientSide || !(entity instanceof Player player)) return;
        int damage = nextDamage(stack.getDamageValue(), extraProgress(level));
        if (damage > 0) {
            stack.setDamageValue(damage);
            return;
        }
        InteractionHand hand = player.getUsedItemHand();
        player.stopUsingItem();
        level.playSound(null, player.blockPosition(), kind.finish, SoundSource.PLAYERS, 0.5F,
                0.9F + level.random.nextFloat() * 0.1F);
        ItemStack used = stack.copy();
        player.setItemInHand(hand, finish(stack, player));
        // BTW's "finishes eating" event is how Capt'n Hook and Soft and Warm are earned; these items are not food in 1.20.
        if (player instanceof ServerPlayer sp) BtcfAdvancementApi.fire(sp, "item_eaten", BtcfAdvancementApi.facts(), used);
    }

    /** What replaces the held stack. Knitting overrides this to hand out the wool and return the needles. */
    protected ItemStack finish(ItemStack stack, Player player) {
        return new ItemStack(item(resultPath));
    }

    protected static Item item(String path) {
        Item i = ForgeRegistries.ITEMS.getValue(path.contains(":") ? new ResourceLocation(path) : new ResourceLocation(BtcfInfo.MOD_ID, path));
        if (i == null || i == net.minecraft.world.item.Items.AIR) {
            throw new IllegalStateException(path + " is not registered");
        }
        return i;
    }

    private static int extraProgress(Level level) {
        DifficultyMode mode = DifficultyData.current(level.getServer());
        return mode.has(EXTRA_PROGRESS) ? mode.getInt(EXTRA_PROGRESS) : 0;
    }

    /** BTW knitting: the stack's {@code display.color} picks the closest knit wool; the needles are left behind. */
    public static class Knitting extends ProgressiveCraftingItem {
        public Knitting(Properties properties) {
            super(properties, Kind.KNIT, "knitting_needles");
        }

        @Override
        protected ItemStack finish(ItemStack stack, Player player) {
            int rgb = stack.getTagElement("display") != null ? stack.getTagElement("display").getInt("color") : 0;
            String colour = WoolColors.NAMES[WoolColors.closestIndex(rgb)];
            ItemStack wool = new ItemStack(item(colour + "_knit_wool"));
            if (!player.getInventory().add(wool)) {
                player.drop(wool, false);
            }
            return new ItemStack(item("knitting_needles"));
        }
    }
}
