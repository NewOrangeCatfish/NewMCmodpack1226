package io.github.neworangecatfish.btcf.death;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.food.DeathDropMath;
import io.github.neworangecatfish.btcf.core.food.FoodTable;
import io.github.neworangecatfish.btcf.core.status.StatusCategory;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.common.util.FakePlayer;

/**
 * What a dying player leaves behind besides the inventory, after BTW CE: mystery meat (2 plus fat level / 2 items,
 * not when the player was just hardcore-respawned) and a 1 in 40 chance of a player head (sure with the battleaxe
 * or the chopping block). Pure decisions live in {@link DeathDropMath}.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class PlayerDeathDrops {
    public static final ResourceLocation CHOPPING_BLOCK = new ResourceLocation(BtcfInfo.MOD_ID, "chopping_block");

    /** Beacon respawn lands later (M5): set this to answer "has this player a bound respawn beacon". Default: none. */
    public static volatile Predicate<ServerPlayer> boundBeacon = p -> false;
    /** Squid possession lands with the mob AI work: "does this player carry a head-crabbed squid". Default: no. */
    public static volatile Predicate<ServerPlayer> headCrabbedSquid = p -> false;

    private PlayerDeathDrops() {
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer) {
            return;
        }
        int looting = ForgeHooks.getLootingLevel(p, e.getSource().getEntity(), e.getSource());
        drops(p, e.getSource(), looting, p.getRandom().nextInt(FoodTable.get().death().headRoll()));
    }

    /** Spawns the drops. {@code headRoll} is the already rolled number in [0, headRoll). Package-visible for the GameTests. */
    public static void drops(ServerPlayer p, DamageSource source, int looting, int headRoll) {
        FoodTable.Death d = FoodTable.get().death();
        dropMysteryMeat(p, d);
        boolean forced = false;
        Entity killer = source.getEntity();
        if (killer instanceof Player kp) {
            ResourceLocation held = ForgeRegistries.ITEMS.getKey(kp.getMainHandItem().getItem());
            forced = held != null && held.equals(new ResourceLocation(BtcfInfo.MOD_ID, "battleaxe"));
        } else {
            forced = source.typeHolder().unwrapKey().map(k -> k.location().equals(CHOPPING_BLOCK)).orElse(false);
        }
        if (DeathDropMath.headDrops(d, headRoll, looting, forced)) {
            ItemStack head = new ItemStack(Items.PLAYER_HEAD);
            head.getOrCreateTag().putString("SkullOwner", p.getGameProfile().getName());
            p.spawnAtLocation(head);
        }
    }

    private static void dropMysteryMeat(ServerPlayer p, FoodTable.Death d) {
        if (headCrabbedSquid.test(p)) {
            return;
        }
        BtcfPlayerData data = BtcfPlayerData.get(p);
        long now = p.getServer().overworld().getGameTime();
        long assigned = data == null ? 0L : data.lastAssignTime;
        if (!DeathDropMath.meatWindowOpen(d, assigned, now)) {
            return;
        }
        DifficultyMode mode = DifficultyData.current(p.getServer());
        DeathDropMath.Meat kind = DeathDropMath.meatKind(boundBeacon.test(p), p.isOnFire(),
                mode.getBool("ShouldBurningAnimalsDropCookedMeat"));
        Item item = switch (kind) {
            case RAW -> item("raw_mystery_meat");
            case ROTTEN_FLESH -> Items.ROTTEN_FLESH;
            case COOKED -> item("cooked_mystery_meat");
            case BURNED -> item("burned_meat");
        };
        if (item == null) {
            return;
        }
        int fat = data == null ? 0 : data.levels[StatusCategory.FAT.ordinal()];
        int count = DeathDropMath.meatCount(d, fat);
        for (int i = 0; i < count; i++) {
            p.spawnAtLocation(new ItemStack(item));
        }
    }

    private static Item item(String name) {
        ResourceLocation id = new ResourceLocation(BtcfInfo.MOD_ID, name);
        return ForgeRegistries.ITEMS.containsKey(id) ? ForgeRegistries.ITEMS.getValue(id) : null;
    }
}
