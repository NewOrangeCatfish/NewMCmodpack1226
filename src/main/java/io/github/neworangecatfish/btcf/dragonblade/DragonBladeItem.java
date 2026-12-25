package io.github.neworangecatfish.btcf.dragonblade;

import io.github.neworangecatfish.btcf.core.dragonblade.DragonBladeRules;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeTier;
import org.jetbrains.annotations.Nullable;

/**
 * A blade of condensed dragon bone charged with one element. A plain sword with a damage bonus against the dragons its
 * element counters ({@link DragonBladeEvents}). Repaired with condensed dragon bone.
 */
public class DragonBladeItem extends SwordItem {
    /** Vanilla's sword adds 1 (the hand) to the tier bonus and the sword's own modifier. */
    private static final float TIER_BONUS = 3.0F;
    private static final Tier TIER = new ForgeTier(3, DragonBladeRules.USES, 8.0F, TIER_BONUS, 10, BlockTags.NEEDS_DIAMOND_TOOL,
            () -> Ingredient.of(DragonBladeRegistry.CONDENSED_DRAGON_BONE.get()));

    public final BladeElement element;

    public DragonBladeItem(BladeElement element, Properties properties) {
        super(TIER, DragonBladeRules.ATTACK_DAMAGE - 1 - (int) TIER_BONUS, DragonBladeRules.ATTACK_SPEED, properties);
        this.element = element;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.btcf.dragon_blade." + element.id,
                Math.round((DragonBladeRules.WEAK_BONUS - 1.0F) * 100.0F)).withStyle(ChatFormatting.GRAY));
    }
}
