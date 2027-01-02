package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW tool blocking. (read) Steel tools, the mattock, the battle axe and swords (here also the Tinkers Sword and Cleaver, see
 * TinkersSwordBlockMixin) have {@code UseAction.BLOCK}, use time 72000,
 * and the player's {@code applyDamage} turns a blocked hit of d into (1 + d) * 0.5 before armor and costs the held item 1
 * durability. Hits that bypass armor are not blocked. Holding sneak (BTW's "special key") does not raise the tool.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ToolBlocking {
    private ToolBlocking() {}

    public static final UseAnim ANIM = UseAnim.BLOCK;
    public static final int USE_TIME = 72000;

    public static InteractionResultHolder<ItemStack> use(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() || hand == InteractionHand.MAIN_HAND && offHandGoesFirst(player)) {
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    /**
     * BTW has no off hand, so this is ours: a sword in the main hand would swallow every right click, so it stays down while
     * the off hand has something to do with it (place a block, eat, drink, draw a bow, stab with a Tinkers dagger).
     */
    private static boolean offHandGoesFirst(Player player) {
        ItemStack off = player.getOffhandItem();
        if (off.isEmpty()) return false;
        if (off.getItem() instanceof BlockItem && player.pick(player.getBlockReach(), 1.0F, false).getType() == HitResult.Type.BLOCK) {
            return true;
        }
        if (off.isEdible()) return player.canEat(off.getItem().getFoodProperties(off, player).canAlwaysEat());
        if (off.is(TINKERS_DAGGERS)) return true;
        return off.getUseAnimation() != UseAnim.NONE && !blocksWith(off);
    }

    /** The damage left after a block, before armor. */
    public static float blocked(float damage) {
        return (1.0F + damage) * 0.5F;
    }

    /** True while the player holds up a blocking tool or sword. Vanilla's {@code Player.isBlocking} only knows shields. */
    public static boolean isBlocking(Player player) {
        return player.isUsingItem() && blocksWith(player.getUseItem()) && player.getUseItem().getUseAnimation() == ANIM;
    }

    /** BTW tools, every sword and the Tinkers swords. */
    public static boolean blocksWith(ItemStack stack) {
        return stack.getItem() instanceof BlockingTool || stack.getItem() instanceof SwordItem || isTinkersSword(stack);
    }

    /** The Tinkers Sword and Cleaver (their own tag; the Dagger is not in it), unless broken. */
    public static boolean isTinkersSword(ItemStack stack) {
        return stack.getCount() == 1 && stack.is(TINKERS_SWORDS) && !(stack.hasTag() && stack.getTag().getBoolean("tic_broken"));
    }

    private static final TagKey<Item> TINKERS_SWORDS = ItemTags.create(new ResourceLocation("tconstruct", "modifiable/melee/sword"));
    private static final TagKey<Item> TINKERS_DAGGERS = ItemTags.create(new ResourceLocation("tconstruct", "modifiable/melee/parry"));

    @SubscribeEvent
    public static void onArrowLoose(net.minecraftforge.event.entity.player.ArrowLooseEvent e) {
        if (!BowRules.isBtwBow(e.getBow().getItem())) return;
        var data = io.github.neworangecatfish.btcf.player.BtcfPlayerData.get(e.getEntity());
        if (data == null) return;
        float m = io.github.neworangecatfish.btcf.core.status.StatusCombiner.combine(data.levels).attack();
        e.setCharge(BowRules.chargeAfterModifier(e.getCharge(), m));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof Player player) || !isBlocking(player)) return;
        if (e.getAmount() <= 0.0F || e.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;
        e.setAmount(blocked(e.getAmount()));
        ItemStack held = player.getUseItem();
        held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
    }
}
