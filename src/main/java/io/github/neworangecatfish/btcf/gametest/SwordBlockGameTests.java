package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.item.NoShields;
import io.github.neworangecatfish.btcf.item.ToolBlocking;
import io.github.neworangecatfish.btcf.mob.squid.SquidState;
import io.github.neworangecatfish.btcf.nightmare.NightmareSquids;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.tinkers.TinkersChecks;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** No shields; swords block instead. The Tinkers tests run with REAL_MODS=tinkers and pass at once without it. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class SwordBlockGameTests {

    private static boolean noTinkers(GameTestHelper h) {
        if (ModList.get().isLoaded("tconstruct")) return false;
        h.succeed();
        return true;
    }

    /** A survival player: the usual mock counts as creative, and Tinkers never wears a creative player's tools. */
    private static Player survivor(GameTestHelper h) {
        return new Player(h.getLevel(), BlockPos.ZERO, 0.0F, new GameProfile(UUID.randomUUID(), "swordblock")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
    }

    private static Player holding(GameTestHelper h, ItemStack main, ItemStack off) {
        Player player = survivor(h);
        var at = h.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, main);
        player.setItemInHand(InteractionHand.OFF_HAND, off);
        return player;
    }

    private static boolean raise(GameTestHelper h, Player player) {
        player.stopUsingItem();
        player.getMainHandItem().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        return ToolBlocking.isBlocking(player);
    }

    /** A 7 damage hit from a mob, as the block sees it. */
    private static float hit(GameTestHelper h, Player player) {
        var attacker = new Pig(EntityType.PIG, h.getLevel());
        var ev = new LivingHurtEvent(player, h.getLevel().damageSources().mobAttack(attacker), 7.0F);
        ToolBlocking.onHurt(ev);
        return ev.getAmount();
    }

    @GameTest(template = "empty", batch = "swordBlockOffHand")
    public static void swordStaysDownWhileTheOffHandHasAJob(GameTestHelper h) {
        var sword = new ItemStack(Items.IRON_SWORD);
        h.assertTrue(raise(h, holding(h, sword, ItemStack.EMPTY)), "empty off hand: blocks");
        h.assertTrue(raise(h, holding(h, sword, new ItemStack(Items.STICK))), "a stick does nothing: blocks");
        h.assertTrue(!raise(h, holding(h, sword, new ItemStack(Items.BOW))), "a bow in the off hand is drawn instead");
        Player builder = holding(h, sword, new ItemStack(Items.TORCH));
        builder.lookAt(EntityAnchorArgument.Anchor.EYES, builder.getEyePosition().add(0.0, 10.0, 0.0));
        h.assertTrue(raise(h, builder), "torch, looking at air: blocks");
        h.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        builder.lookAt(EntityAnchorArgument.Anchor.EYES, builder.position().add(0.0, -1.0, 0.0));
        h.assertTrue(!raise(h, builder), "torch, looking at a block: the torch is placed");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "swordBlockParry")
    public static void aRaisedSwordParriesASquidTentacle(GameTestHelper h) {
        Squid squid = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(4, 2, 4));
        var sword = new ItemStack(Items.IRON_SWORD);
        Player player = holding(h, sword, ItemStack.EMPTY);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, squid.position());
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            h.assertTrue(!NightmareSquids.parried(squid, new SquidState(), player), "sword down: no parry");
            h.assertTrue(raise(h, player), "sword up");
            h.assertTrue(NightmareSquids.parried(squid, new SquidState(), player), "sword up and facing the squid: parried");
            h.assertTrue(sword.getDamageValue() >= 2, "the parry wears the sword: " + sword.getDamageValue());
        } finally {
            NightmareState.forceEnabled(null);
            NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "noShields")
    public static void nothingMakesOrHandsOutAShield(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var access = server.registryAccess();
        for (var recipe : server.getRecipeManager().getRecipes()) {
            h.assertTrue(!NoShields.isShield(recipe.getResultItem(access)), "recipe still makes a shield: " + recipe.getId());
        }
        for (String id : new String[] {"minecraft:shield_decoration", "tconstruct:tools/armor/travelers/shield",
                "tconstruct:tools/armor/travelers/shield_wood", "tconstruct:tools/armor/plate/plate_shield",
                "tconstruct:tools/parts/builder/shield_core", "tconstruct:tools/parts/casting/shield_core_composite",
                "tconstruct:tools/modifiers/ability/blocking"}) {
            h.assertTrue(server.getRecipeManager().byKey(new ResourceLocation(id)).isEmpty(), "recipe is still there: " + id);
        }
        var params = new LootParams.Builder(h.getLevel()).create(LootContextParamSets.EMPTY);
        ObjectArrayList<ItemStack> loot = new ObjectArrayList<>(List.of(new ItemStack(Items.SHIELD), new ItemStack(Items.STICK)));
        loot = ForgeHooks.modifyLoot(new ResourceLocation("btcf", "test"), loot, new LootContext.Builder(params).create(null));
        h.assertTrue(loot.size() == 1 && loot.get(0).is(Items.STICK), "the loot filter leaves the stick only: " + loot);
        h.assertTrue(server.getAdvancements().getAdvancement(new ResourceLocation("minecraft", "story/deflect_arrow")) == null,
                "the block-with-a-shield advancement is gone");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "swordBlockTinkers")
    public static void tinkersSwordsBlock(GameTestHelper h) {
        if (noTinkers(h)) return;
        for (String id : new String[] {"tconstruct:sword", "tconstruct:cleaver"}) {
            ItemStack sword = TinkersChecks.tool(id, "tconstruct:iron");
            h.assertTrue(sword.getUseAnimation() == UseAnim.BLOCK && sword.getUseDuration() == 72000, id + " has the block use");
            Player player = holding(h, sword, ItemStack.EMPTY);
            h.assertTrue(raise(h, player), id + " raises: " + sword.getTag());
            int before = sword.getDamageValue();
            h.assertTrue(hit(h, player) == 4.0F, id + " turns 7 into 4");
            h.assertTrue(sword.getDamageValue() == before + 1, id + " wears by 1: " + before + " -> " + sword.getDamageValue());
            sword.getOrCreateTag().putBoolean("tic_broken", true);
            h.assertTrue(!raise(h, player), "a broken " + id + " does not block");
        }
        h.assertTrue(!raise(h, holding(h, TinkersChecks.tool("tconstruct:sword", "tconstruct:iron"),
                TinkersChecks.tool("tconstruct:dagger", "tconstruct:iron"))), "an off hand dagger stabs instead of the block");
        for (String id : new String[] {"tconstruct:dagger", "tconstruct:pickaxe"}) {
            ItemStack tool = TinkersChecks.tool(id, "tconstruct:iron");
            h.assertTrue(!raise(h, holding(h, tool, ItemStack.EMPTY)), id + " does not block");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "swordBlockTinkers")
    public static void tinkersHandsOutNoBattlesign(GameTestHelper h) {
        if (noTinkers(h)) return;
        var adv = h.getLevel().getServer().getAdvancements().getAdvancement(new ResourceLocation("tconstruct", "world/ancient_tools"));
        h.assertTrue(adv != null && adv.getCriteria().size() == 3 && !adv.getCriteria().containsKey("battlesign"),
                "the ancient tools advancement asks for the three other tools");
        h.assertTrue(TinkersChecks.piglinsCarryNothing(), "piglins no longer carry a battlesign");
        h.succeed();
    }
}
