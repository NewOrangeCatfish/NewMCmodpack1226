package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW tool blocking. (read) Steel tools, the mattock, the battle axe and swords have {@code UseAction.BLOCK}, use time 72000,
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
        if (player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    /** The damage left after a block, before armor. */
    public static float blocked(float damage) {
        return (1.0F + damage) * 0.5F;
    }

    public static boolean isBlocking(Player player) {
        return player.isUsingItem() && blocksWith(player.getUseItem().getItem());
    }

    /** BTW tools and every sword block. */
    public static boolean blocksWith(net.minecraft.world.item.Item item) {
        return item instanceof BlockingTool || item instanceof net.minecraft.world.item.SwordItem;
    }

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
