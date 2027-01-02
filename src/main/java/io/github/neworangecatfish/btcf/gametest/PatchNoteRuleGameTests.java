package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRecipeRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconKind;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconLocations;
import io.github.neworangecatfish.btcf.mob.AnimalEvents;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareDrops;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** The second pass over the BTW and Nightmare Mode patch notes: drops, recipes and mob rules. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PatchNoteRuleGameTests {
    private static final String ARENA = "arena";
    private static final String BATCH = "patchNoteRules";
    /** Tests that force Nightmare state do it and undo it inside one tick. */
    private static final String NIGHTMARE = "patchNoteNightmare";
    private static final BlockPos P = new BlockPos(2, 2, 2);

    private static void nightmare(NightmareStage stage, boolean eclipse, Runnable body) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(stage, false, eclipse);
            body.run();
        } finally {
            NightmareState.forceEnabled(null);
            NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
        }
    }

    // ------------------------------------------------------------------ BTW 3.0.0: silk touch gave the loose variant

    @GameTest(template = ARENA, batch = BATCH)
    public static void silkTouchKeepsTheBlockItself(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Player p = h.makeMockPlayer();
        String[][] cases = {
                {"minecraft:stone", "diamond_pickaxe"}, {"minecraft:cobblestone", "diamond_pickaxe"},
                {"minecraft:cobbled_deepslate", "diamond_pickaxe"}, {"minecraft:bricks", "diamond_pickaxe"},
                {"minecraft:nether_bricks", "diamond_pickaxe"}, {"minecraft:grass_block", "diamond_shovel"},
                {"minecraft:mycelium", "diamond_shovel"}, {"minecraft:podzol", "diamond_shovel"},
                {"minecraft:gravel", "diamond_shovel"}, {"minecraft:bookshelf", "diamond_axe"},
                {"btcf:deep_strata_cobblestone", "diamond_pickaxe"}, {"btcf:sparse_mycelium", "diamond_shovel"}};
        List<String> wrong = new ArrayList<>();
        for (String[] c : cases) {
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(c[0]));
            ItemStack tool = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(c[1])));
            tool.enchant(Enchantments.SILK_TOUCH, 1);
            List<ItemStack> got = Block.getDrops(block.defaultBlockState(), level, h.absolutePos(P), null, p, tool);
            if (got.size() != 1 || !got.get(0).is(block.asItem()) || got.get(0).getCount() != 1) wrong.add(c[0] + " -> " + got);
        }
        h.assertTrue(wrong.isEmpty(), "silk touch must give the block: " + wrong);
        List<ItemStack> plain = Block.getDrops(Blocks.STONE.defaultBlockState(), level, h.absolutePos(P), null, p,
                new ItemStack(Items.DIAMOND_PICKAXE));
        h.assertTrue(plain.size() == 1 && plain.get(0).is(BtcfItems.get("loose_cobblestone")), "no silk touch: " + plain);
        h.succeed();
    }

    // ------------------------------------------------------------------ BTW 3.0.0: suffocation

    private static int itemsAround(GameTestHelper h, LivingEntity e) {
        int n = 0;
        for (ItemEntity it : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(e.blockPosition()).inflate(3))) {
            n += it.getItem().getCount();
            it.discard();
        }
        return n;
    }

    @GameTest(template = ARENA, batch = BATCH)
    public static void aMobThatSuffocatesDropsNothingUnlessItCarriesPlayerItems(GameTestHelper h) {
        Mob control = h.spawnWithNoFreeWill(EntityType.COW, P);
        itemsAround(h, control);
        control.hurt(control.damageSources().generic(), 1000);
        h.assertTrue(itemsAround(h, control) > 0, "a cow that dies another way drops its meat");

        Mob cow = h.spawnWithNoFreeWill(EntityType.COW, P);
        cow.hurt(cow.damageSources().inWall(), 1000);
        h.assertTrue(!cow.isAlive(), "the cow died");
        int n = itemsAround(h, cow);
        h.assertTrue(n == 0, "a suffocated cow dropped " + n + " items");

        Mob zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, P);
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
        zombie.setGuaranteedDrop(EquipmentSlot.MAINHAND); // what picking up a player's sword does
        zombie.hurt(zombie.damageSources().inWall(), 1000);
        List<ItemEntity> left = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(zombie.blockPosition()).inflate(3));
        h.assertTrue(left.stream().anyMatch(it -> it.getItem().is(Items.DIAMOND_SWORD)), "the picked-up sword is not lost: " + left);
        left.forEach(ItemEntity::discard);
        h.succeed();
    }

    @GameTest(template = ARENA, batch = BATCH)
    public static void aChoppingBlockDoesNotSuffocate(GameTestHelper h) {
        for (String id : new String[] {"chopping_block", "chopping_block_dirty"}) {
            BlockState state = BtcfBlocks.get(id).defaultBlockState();
            h.setBlock(P, state);
            h.assertTrue(!state.isSuffocating(h.getLevel(), h.absolutePos(P)), id + " must not suffocate");
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ NM 1.1.7: the water bottle comes back

    @GameTest(template = ARENA, batch = BATCH)
    public static void nightmareBreadDoughGivesTheBottleBack(GameTestHelper h) {
        // the recipe manager holds a Nightmare recipe only while Nightmare is on, so ask for the full list
        ResourceLocation id = new ResourceLocation(BtcfInfo.MOD_ID, "nightmare_bread_dough");
        var recipe = io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap.fullRecipes().stream()
                .filter(r -> r.getId().equals(id)).findFirst();
        h.assertTrue(recipe.isPresent(), "btcf:nightmare_bread_dough exists");
        TransientCraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override
            public ItemStack quickMoveStack(Player p, int i) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player p) {
                return true;
            }
        }, 3, 3);
        grid.setItem(0, PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER));
        grid.setItem(1, new ItemStack(BtcfItems.get("flour")));
        grid.setItem(2, new ItemStack(BtcfItems.get("flour")));
        CraftingRecipe r = (CraftingRecipe) recipe.get();
        h.assertTrue(r.matches(grid, h.getLevel()), "water bottle and two flour match");
        h.assertTrue(r.assemble(grid, h.getLevel().registryAccess()).is(BtcfItems.get("bread_dough")), "gives bread dough");
        var left = r.getRemainingItems(grid);
        h.assertTrue(left.get(0).is(Items.GLASS_BOTTLE) && left.get(1).isEmpty(), "the bottle stays behind: " + left);
        h.assertTrue(NightmareRecipeRules.visible("btcf", "nightmare_bread_dough", true)
                && !NightmareRecipeRules.visible("btcf", "nightmare_bread_dough", false), "only with Nightmare on");
        h.assertTrue(!NightmareRecipeRules.visible("btcf", "crafting/shapeless/0152_bread_dough", true)
                && NightmareRecipeRules.visible("btcf", "crafting/shapeless/0152_bread_dough", false), "the BTW one only with it off");
        h.succeed();
    }

    // ------------------------------------------------------------------ NM 1.1.7: these zombies never spawn with gear

    @GameTest(template = ARENA, batch = BATCH)
    public static void bloodStoneAndShadowZombiesSpawnBareHanded(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        DifficultyInstance hardest = new DifficultyInstance(Difficulty.HARD, 100_000_000L, 100_000_000L, 1.0F);
        List<EntityType<? extends Zombie>> types = List.of(BtcfMobs.BLOOD_ZOMBIE.get(), BtcfMobs.STONE_ZOMBIE.get(),
                BtcfMobs.SHADOW_ZOMBIE.get());
        for (EntityType<? extends Zombie> type : types) {
            for (int i = 0; i < 300; i++) {
                Zombie z = type.create(level);
                z.moveTo(h.absolutePos(P).getX(), h.absolutePos(P).getY(), h.absolutePos(P).getZ(), 0, 0);
                z.finalizeSpawn(level, hardest, MobSpawnType.NATURAL, new Zombie.ZombieGroupData(false, false), null);
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    h.assertTrue(z.getItemBySlot(slot).isEmpty(), type.getDescriptionId() + " spawned with " + z.getItemBySlot(slot));
                }
            }
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ NM 1.1.2: no scrolls from bats and creepers

    private static int scrolls(Mob mob) {
        int n = 0;
        for (int i = 0; i < 6000; i++) {
            LivingDropsEvent event = new LivingDropsEvent(mob, mob.damageSources().generic(), new ArrayList<>(), 0, true);
            AnimalEvents.drops(event);
            for (ItemEntity it : event.getDrops()) {
                if (it.getItem().is(BtcfItems.get("arcane_scroll"))) n++;
            }
        }
        return n;
    }

    @GameTest(template = ARENA, batch = NIGHTMARE)
    public static void batsAndCreepersDropNoScrollInNightmare(GameTestHelper h) {
        Mob bat = h.spawnWithNoFreeWill(EntityType.BAT, P);
        Mob creeper = h.spawnWithNoFreeWill(EntityType.CREEPER, P);
        h.assertTrue(scrolls(bat) > 0 && scrolls(creeper) > 0, "without Nightmare both drop a scroll now and then");
        nightmare(NightmareStage.PRE_HARDMODE, false, () -> {
            h.assertTrue(scrolls(bat) == 0, "no bat scroll in Nightmare");
            h.assertTrue(scrolls(creeper) == 0, "no creeper scroll in Nightmare");
        });
        bat.discard();
        creeper.discard();
        h.succeed();
    }

    // ------------------------------------------------------------------ NM 1.1.6: eyes of ender only after the dragon

    private static boolean eyes(Mob enderman) {
        boolean seen = false;
        for (int i = 0; i < 100; i++) {
            seen |= NightmareDrops.eclipseDrops(enderman, 0).stream().anyMatch(s -> s.is(Items.ENDER_EYE));
        }
        return seen;
    }

    @GameTest(template = ARENA, batch = NIGHTMARE)
    public static void eclipsedEndermenDropEyesOnlyAfterTheDragon(GameTestHelper h) {
        Mob enderman = h.spawnWithNoFreeWill(EntityType.ENDERMAN, P);
        nightmare(NightmareStage.POST_WITHER, true, () -> {
            try {
                NightmareState.forceQol(null, null, true); // total eclipse opens the other eclipse loot before the dragon
                NightmareMobs.applyEclipse(enderman);
                h.assertTrue(!eyes(enderman), "no eyes of ender before the dragon is dead");
                NightmareState.force(NightmareStage.POST_DRAGON, false, true);
                h.assertTrue(eyes(enderman), "eyes of ender after the dragon");
            } finally {
                NightmareState.forceQol(null, null, null);
            }
        });
        enderman.discard();
        h.succeed();
    }

    // ------------------------------------------------------------------ NM 1.1.0: a repellent beacon also stops the swap

    /** Spawns spiders and counts how many were swapped for a jungle spider on joining. */
    private static int swapped(GameTestHelper h) {
        int n = 0;
        for (int i = 0; i < 200; i++) {
            Mob spider = h.spawnWithNoFreeWill(EntityType.SPIDER, P);
            if (!spider.isAddedToWorld()) n++;
            spider.discard();
        }
        h.getLevel().getEntitiesOfClass(Mob.class, new AABB(h.absolutePos(P)).inflate(3),
                m -> m.getType() == BtcfMobs.JUNGLE_SPIDER.get()).forEach(Mob::discard);
        return n;
    }

    @GameTest(template = ARENA, batch = NIGHTMARE)
    public static void aRepellentBeaconStopsTheJungleSpiderSwap(GameTestHelper h) {
        BeaconLocations beacons = BeaconLocations.get(h.getLevel());
        List<BeaconLocations.Point> others = beacons.points().stream().filter(b -> b.kind == BeaconKind.JUNGLE_REPEL).toList();
        others.forEach(b -> beacons.remove(b.pos));
        BlockPos at = h.absolutePos(P);
        try {
            nightmare(NightmareStage.POST_WITHER, false, () -> {
                h.assertTrue(swapped(h) > 0, "spiders turn into jungle spiders without a beacon");
                beacons.set(at, BeaconKind.JUNGLE_REPEL, 1);
                int n = swapped(h);
                h.assertTrue(n == 0, n + " jungle spiders beside a repellent beacon");
            });
        } finally {
            beacons.remove(at);
            others.forEach(b -> beacons.set(b.pos, b.kind, b.level));
        }
        h.succeed();
    }
}
