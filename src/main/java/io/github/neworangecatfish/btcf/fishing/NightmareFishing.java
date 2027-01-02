package io.github.neworangecatfish.btcf.fishing;

import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareFishingRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Nightmare Mode's special catches: rolled when the bobber bites, given on reel-in, with its "Fishing Alerts" message. */
public final class NightmareFishing {
    private NightmareFishing() {}

    private static final String TAG = "btcf_nm_catch";

    /** Test seam: the next roll. -1 = random. */
    public static int rollOverride = -1;

    /** Rolls what is on the hook at the bite, and rings like a gem when it is not a fish. */
    public static void onBite(FishingHook hook, ServerLevel level) {
        hook.getPersistentData().remove(TAG);
        if (!NightmareState.enabled()) return;
        int progress = NightmareState.stage().progress();
        int roll = rollOverride >= 0 ? rollOverride : level.getRandom().nextInt(NightmareFishingRules.range(progress, level.getMoonPhase(), BaitedHooks.isIron(hook)));
        String item = NightmareFishingRules.catchAt(progress, roll);
        if (item == null) return;
        hook.getPersistentData().putString(TAG, item);
        Player owner = hook.getPlayerOwner();
        if (owner != null) {
            level.playSound(null, owner.blockPosition(), SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.PLAYERS, 2.0F,
                    1.0F + (float) level.getRandom().nextGaussian());
        }
    }

    /** The special catch on this hook (and the announcement), or an empty stack for an ordinary fish. */
    public static ItemStack take(FishingHook hook, Player player, int moonPhase) {
        String id = hook.getPersistentData().getString(TAG);
        hook.getPersistentData().remove(TAG);
        if (id.isEmpty() || !NightmareState.enabled()) return ItemStack.EMPTY;
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (item == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        if (BtcfConfig.nightmareFishingAlerts() && player instanceof ServerPlayer sp) {
            sp.sendSystemMessage(announcement(stack, id, NightmareState.stage().progress(), moonPhase));
        }
        return stack;
    }

    static Component announcement(ItemStack stack, String id, int progress, int moonPhase) {
        double percent = NightmareFishingRules.rarityPercent(id, progress, moonPhase);
        String name = NightmareFishingRules.rarityName(percent);
        ChatFormatting colour = switch (name) {
            case "Common" -> ChatFormatting.WHITE;
            case "Uncommon" -> ChatFormatting.YELLOW;
            case "Rare" -> ChatFormatting.BLUE;
            case "Epic" -> ChatFormatting.RED;
            case "Legendary" -> ChatFormatting.LIGHT_PURPLE;
            default -> ChatFormatting.GOLD;
        };
        return Component.translatable("message.btcf.fishing_alert", stack.getHoverName(), NightmareFishingRules.format(percent), name)
                .withStyle(colour);
    }
}
