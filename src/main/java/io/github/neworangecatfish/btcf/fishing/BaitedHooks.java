package io.github.neworangecatfish.btcf.fishing;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW baited fishing. Only a bobber cast from a baited rod can get a bite (a plain rod catches nothing). The bite
 * chance comes from {@link BaitedFishing}; reeling in during a bite gives a raw cod (1 in 100: worn leather boots),
 * uses the bait up and turns the baited rod back into a plain fishing rod. The vanilla loot table is not used.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BaitedHooks {
    private BaitedHooks() {}

    public static final String TAG = "btcf_baited";
    public static final String IRON = "btcf_baited_iron";

    /** Test seams: GameTest arenas have a roof and a fixed clock. {@code null} / {@code -1} = use the real world. */
    public static Boolean skyOverride = null;
    public static int denominatorOverride = -1;
    public static Boolean bootsOverride = null;

    public static boolean isBaitedRod(ItemStack s) {
        return !s.isEmpty() && (s.getItem() == BtcfItems.get("baited_fishing_rod") || isAlwaysBaited(s));
    }

    /** Nightmare Mode's iron rod needs no bait and loses none. */
    private static boolean isAlwaysBaited(ItemStack s) {
        return s.getItem() instanceof io.github.neworangecatfish.btcf.nightmare.IronFishingRodItem;
    }

    public static boolean isIron(FishingHook hook) {
        return hook.getPersistentData().getBoolean(IRON);
    }

    public static boolean isBaited(FishingHook hook) {
        return hook.getPersistentData().getBoolean(TAG);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof FishingHook hook)) return;
        Player p = hook.getPlayerOwner();
        if (p == null) return;
        if (isBaitedRod(p.getMainHandItem()) || (!(p.getMainHandItem().getItem() instanceof net.minecraft.world.item.FishingRodItem)
                && isBaitedRod(p.getOffhandItem()))) {
            hook.getPersistentData().putBoolean(TAG, true);
            var rod = p.getMainHandItem().getItem() instanceof net.minecraft.world.item.FishingRodItem ? p.getMainHandItem() : p.getOffhandItem();
            if (isAlwaysBaited(rod)) hook.getPersistentData().putBoolean(IRON, true);
        }
    }

    /** Called from the hook mixin in place of vanilla's lure logic. */
    public static boolean mayBite(FishingHook hook, BlockPos pos) {
        if (!isBaited(hook) || !(hook.level() instanceof ServerLevel level)) return false;
        if (level.getRandom().nextInt(denominator(level, pos, isIron(hook))) != 0) return false;
        boolean sky = skyOverride != null ? skyOverride : level.canSeeSky(pos.above());
        boolean bite = sky && pond(level, pos, isIron(hook) ? 1 : 2);
        if (bite) NightmareFishing.onBite(hook, level);
        return bite;
    }

    public static int denominator(Level level, BlockPos pos) {
        return denominator(level, pos, false);
    }

    public static int denominator(Level level, BlockPos pos, boolean ironRod) {
        if (denominatorOverride > 0) return denominatorOverride;
        if (io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()) {
            return BaitedFishing.nightmareDenominator(level.getDayTime(), level.getMoonPhase(), level.isRainingAt(pos.above()),
                    io.github.neworangecatfish.btcf.nightmare.NightmareState.bloodMoon(), ironRod);
        }
        return BaitedFishing.biteDenominator(level.getDayTime(), level.getMoonPhase(), level.isRainingAt(pos.above()));
    }

    public static boolean pond(Level level, BlockPos pos) {
        return pond(level, pos, 2);
    }

    public static boolean pond(Level level, BlockPos pos, int reach) {
        return BaitedFishing.pondLargeEnough((dx, dy, dz) -> {
            FluidState f = level.getFluidState(pos.offset(dx, dy, dz));
            return f.isSource() && f.is(FluidTags.WATER);
        }, reach);
    }

    @SubscribeEvent
    public static void onFished(ItemFishedEvent event) {
        FishingHook hook = event.getHookEntity();
        if (!isBaited(hook) || !(hook.level() instanceof ServerLevel level)) return;
        Player p = hook.getPlayerOwner();
        if (p == null) return;
        event.setCanceled(true);
        ItemStack catchStack = new ItemStack(Items.COD);
        if (bootsOverride != null ? bootsOverride : BaitedFishing.bootsInsteadOfFish(level.getRandom())) {
            catchStack = new ItemStack(Items.LEATHER_BOOTS);
            catchStack.setDamageValue(BaitedFishing.bootsDamage(level.getRandom(), Items.LEATHER_BOOTS.getMaxDamage()));
        }
        ItemStack special = NightmareFishing.take(hook, p, level.getMoonPhase());
        if (catchStack.is(Items.COD) && !special.isEmpty()) catchStack = special;
        ItemEntity e = new ItemEntity(level, hook.getX(), hook.getY(), hook.getZ(), catchStack);
        Vec3 d = p.position().subtract(hook.position());
        e.setDeltaMovement(d.x * 0.1, d.y * 0.1 + Math.sqrt(d.length()) * 0.08, d.z * 0.1);
        level.addFreshEntity(e);
        p.awardStat(Stats.FISH_CAUGHT, 1);
        // Cancelling the event skips vanilla's own trigger, so "Fishy Business" and friends are fired here.
        if (p instanceof ServerPlayer sp) {
            ItemStack rod = isBaitedRod(sp.getMainHandItem()) ? sp.getMainHandItem() : sp.getOffhandItem();
            CriteriaTriggers.FISHING_ROD_HOOKED.trigger(sp, rod, hook, java.util.List.of(catchStack));
        }
        hook.getPersistentData().putBoolean(TAG, false);
        loseBait(p);
    }

    /** The baited rod in hand becomes a plain fishing rod with the same wear and tag. */
    public static void loseBait(Player p) {
        ItemStack main = p.getMainHandItem();
        ItemStack used = main.getItem() instanceof net.minecraft.world.item.FishingRodItem ? main : p.getOffhandItem();
        if (!used.isEmpty() && isAlwaysBaited(used)) return;
        for (InteractionHand h : InteractionHand.values()) {
            ItemStack s = p.getItemInHand(h);
            if (!isBaitedRod(s)) continue;
            ItemStack plain = new ItemStack(Items.FISHING_ROD);
            plain.setDamageValue(s.getDamageValue());
            if (s.hasTag()) plain.setTag(s.getTag().copy());
            p.setItemInHand(h, plain);
            return;
        }
    }
}
