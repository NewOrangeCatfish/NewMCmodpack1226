package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.PathPlayers.join;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.succeed;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.endgame.beacon.BtcfBeaconBlockEntity;
import io.github.neworangecatfish.btcf.endgame.beacon.RespawnBeacons;
import io.github.neworangecatfish.btcf.item.BlastingOil;
import io.github.neworangecatfish.btcf.recipe.logic.WoolColors;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * BTW behaviour that was missing until the play-path tests looked for it: unstable blasting oil, baiting a rod by using
 * it, and the wool boots a level 4 steel beacon makes. Every test has its own batch.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BtwGapGameTests {

    private static ItemEntity drop(GameTestHelper h, Vec3 rel, ItemStack stack) {
        Vec3 at = h.absoluteVec(rel);
        ItemEntity e = new ItemEntity(h.getLevel(), at.x, at.y, at.z, stack);
        e.setDeltaMovement(Vec3.ZERO);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static ItemStack oil(int n) {
        return new ItemStack(BtcfItems.get("blasting_oil"), n);
    }

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.OBSIDIAN);
    }

    @GameTest(template = "arena", batch = "oil_numbers")
    public static void blastingOilPowerFollowsBtw(GameTestHelper h) {
        h.assertTrue(BlastingOil.stackPower(1) == 1.5F, "one dropped oil: 1.5");
        h.assertTrue(Math.abs(BlastingOil.stackPower(64) - 4.0F) < 1.0E-4F, "a full stack: 4");
        ServerPlayer p = join(h, new BlockPos(1, 1, 1));
        p.getInventory().add(oil(1));
        h.assertTrue(BlastingOil.carriedPower(p.getInventory()) == 1.5F, "little explosive: at least 1.5");
        p.getInventory().add(new ItemStack(Items.TNT));
        h.assertTrue(BlastingOil.carriedPower(p.getInventory()) == 5.0F, "one TNT: 4 plus 1, got " + BlastingOil.carriedPower(p.getInventory()));
        p.getInventory().add(new ItemStack(Items.GUNPOWDER, 64));
        h.assertTrue(BlastingOil.carriedPower(p.getInventory()) == 10.0F, "capped at 10");
        p.getInventory().clearContent();
        succeed(h, p);
    }

    @GameTest(template = "arena", batch = "oil_damage", timeoutTicks = 100)
    public static void droppedBlastingOilGoesOffWhenDamaged(GameTestHelper h) {
        floor(h);
        ItemEntity bread = drop(h, new Vec3(1.5, 1.1, 1.5), new ItemStack(Items.BREAD));
        ItemEntity stack = drop(h, new Vec3(3.5, 1.1, 3.5), oil(4));
        h.setBlock(new BlockPos(5, 1, 3), Blocks.DIRT);
        h.runAfterDelay(10, () -> {
            h.assertTrue(stack.isAlive(), "resting oil is left alone");
            bread.hurt(h.getLevel().damageSources().generic(), 1.0F);
            stack.hurt(h.getLevel().damageSources().generic(), 1.0F);
            h.assertTrue(stack.isRemoved(), "the oil is gone");
            h.assertTrue(h.getBlockState(new BlockPos(5, 1, 3)).isAir(), "its blast broke the dirt beside it");
            bread.discard();
            h.succeed();
        });
    }

    @GameTest(template = "arena", batch = "oil_fall", timeoutTicks = 100)
    public static void droppedBlastingOilGoesOffAfterAFall(GameTestHelper h) {
        floor(h);
        ItemEntity low = drop(h, new Vec3(1.5, 3.0, 1.5), oil(1)); // 2 blocks up
        h.runAfterDelay(30, () -> {
            h.assertTrue(low.isAlive(), "a 2 block fall is safe");
            low.discard();
            ItemEntity high = drop(h, new Vec3(4.5, 6.5, 4.5), oil(1)); // 5.5 blocks up
            h.runAfterDelay(30, () -> {
                h.assertTrue(high.isRemoved(), "a 5 block fall sets it off");
                h.succeed();
            });
        });
    }

    /** Hurt while carrying: everything explosive goes up, the inventory is gone, and "Blasted Away" is earned. */
    @GameTest(template = "arena", batch = "oil_carried")
    public static void carriedBlastingOilKillsAHurtPlayer(GameTestHelper h) {
        floor(h);
        String id = "btcf:iron_age/exploded_with_blasting_oil";
        ServerPlayer p = join(h, new BlockPos(3, 1, 3));
        PathPlayers.unlock(h, p, id);
        PathPlayers.endSpawnProtection(p);
        p.getInventory().add(new ItemStack(Items.BREAD, 5));
        p.hurt(h.getLevel().damageSources().generic(), 1.0F);
        h.assertTrue(p.isAlive() && p.getHealth() == 19.0F, "without oil a hit is just a hit");
        p.getInventory().add(oil(2));
        p.invulnerableTime = 0;
        // the combat log is wiped once the death is over, so read the message while the player is dying
        java.util.List<String> message = new java.util.ArrayList<>();
        java.util.function.Consumer<LivingDeathEvent> listener = e -> {
            if (e.getEntity() == p) message.add(p.getCombatTracker().getDeathMessage().getString());
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDeathEvent.class, listener);
        try {
            p.hurt(h.getLevel().damageSources().generic(), 1.0F);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
        h.assertTrue(p.isDeadOrDying(), "the player blew up, health " + p.getHealth());
        h.assertTrue(p.getInventory().isEmpty(), "BTW clears the inventory");
        h.assertTrue(message.size() == 1 && message.get(0).contains("blasting oil"),
                "one death, with its own message: " + message);
        PathPlayers.expect(h, p, id);
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(8)).forEach(ItemEntity::discard);
        succeed(h, p);
    }

    @GameTest(template = "arena", batch = "bait_use")
    public static void usingARodWithBaitOnTheHotbarBaitsIt(GameTestHelper h) {
        String id = "btcf:getting_started/bait_fishing_rod";
        ServerPlayer p = join(h, new BlockPos(3, 1, 3));
        PathPlayers.unlock(h, p, id);
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        rod.setDamageValue(5);
        p.setItemInHand(InteractionHand.MAIN_HAND, rod);
        // no bait: the rod casts as usual
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.fishing != null, "without bait the rod casts");
        p.fishing.discard();
        p.fishing = null;
        p.getInventory().setItem(3, new ItemStack(Items.SPIDER_EYE, 2));
        ItemStack held = p.getMainHandItem();
        int damage = held.getDamageValue();
        p.gameMode.useItem(p, h.getLevel(), held, InteractionHand.MAIN_HAND);
        h.assertTrue(p.fishing == null, "baiting does not cast");
        h.assertTrue(p.getMainHandItem().is(BtcfItems.get("baited_fishing_rod")), "the rod is baited, got " + p.getMainHandItem());
        h.assertTrue(p.getMainHandItem().getDamageValue() == damage, "its wear stays");
        h.assertTrue(p.getInventory().getItem(3).getCount() == 1, "one bait used");
        PathPlayers.expect(h, p, id);
        succeed(h, p);
    }

    @GameTest(template = "endgame_arena", batch = "beacon_boots")
    public static void levelFourSteelBeaconTurnsKnitWoolIntoBoots(GameTestHelper h) {
        BlockPos at = new BlockPos(6, 6, 6);
        for (int n = 1; n <= 4; n++) {
            for (int x = -n; x <= n; x++) {
                for (int z = -n; z <= n; z++) h.setBlock(at.offset(x, -n, z), BtcfBlocks.get("soulforged_steel_block"));
            }
        }
        h.setBlock(at, EndgameRegistry.BEACON.get());
        BlockPos abs = h.absolutePos(at);
        BtcfBeaconBlockEntity.forceSky(h.getLevel(), abs, true);
        BtcfBeaconBlockEntity be = (BtcfBeaconBlockEntity) h.getBlockEntity(at);
        be.updatePowerState(h.getLevel());
        ServerPlayer p = join(h, new BlockPos(6, 6, 8));
        ItemStack wool = new ItemStack(BtcfItems.get("red_knit_wool"), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, wool);
        h.assertTrue(RespawnBeacons.tryBind(p, h.getLevel(), abs, be, p.getMainHandItem()), "used");
        h.assertTrue(wool.getCount() == 1, "one knit wool taken");
        ItemStack boots = p.getInventory().items.stream().filter(s -> s.is(BtcfItems.get("wool_boots"))).findFirst().orElse(ItemStack.EMPTY);
        h.assertTrue(!boots.isEmpty(), "wool boots handed out");
        h.assertTrue(boots.getTagElement("display").getInt("color") == WoolColors.RGB[WoolColors.indexOf("red")], "in the wool's colour");
        BtcfBeaconBlockEntity.forceSky(h.getLevel(), abs, null);
        succeed(h, p);
    }
}
