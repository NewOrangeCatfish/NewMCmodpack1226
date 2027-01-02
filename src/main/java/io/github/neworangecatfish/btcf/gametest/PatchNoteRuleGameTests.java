package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRecipeRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconKind;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconLocations;
import io.github.neworangecatfish.btcf.mob.AnimalEvents;
import io.github.neworangecatfish.btcf.mob.ai.GrazeGoal;
import io.github.neworangecatfish.btcf.mob.ai.Grazing;
import io.github.neworangecatfish.btcf.mob.AnimalSpecies;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconEffects;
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
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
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

    /** How many scrolls the mob drops in {@code deaths} deaths, stopping at the first. */
    private static int scrolls(Mob mob, int deaths) {
        int n = 0;
        for (int i = 0; i < deaths && n == 0; i++) {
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
        h.assertTrue(scrolls(bat, 40000) > 0 && scrolls(creeper, 40000) > 0, "without Nightmare both drop a scroll now and then");
        nightmare(NightmareStage.PRE_HARDMODE, false, () -> {
            h.assertTrue(scrolls(bat, 6000) == 0, "no bat scroll in Nightmare");
            h.assertTrue(scrolls(creeper, 6000) == 0, "no creeper scroll in Nightmare");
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

    // ------------------------------------------------------------------ BTW 1.x: grazing slabs, hungry babies, beacon spawns

    private static final String OLD = "patchNoteOldRules";

    @GameTest(template = ARENA, batch = OLD)
    public static void animalsGrazeSlabsAndSparseSoil(GameTestHelper h) {
        BlockPos soil = new BlockPos(2, 1, 2);
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 2, 2));
        for (String[] c : new String[][] {{"grass_slab", "dirt_slab"}, {"loose_sparse_grass", "loose_dirt"},
                {"loose_sparse_grass_slab", "loose_dirt_slab"}}) {
            boolean hungryOnly = c[0].startsWith("loose");
            h.setBlock(soil, BtcfBlocks.get(c[0]));
            AnimalEvents.cap(cow).ifPresent(x -> x.hunger.load(0, 6000, 24000));
            BlockPos seen = Grazing.target(cow, AnimalSpecies.COW, h.absolutePos(new BlockPos(2, 2, 2)));
            h.assertTrue(hungryOnly == (seen == null), "a hungry cow and " + c[0]);
            AnimalEvents.cap(cow).ifPresent(x -> x.hunger.load(2, 6000, 24000));
            BlockPos target = Grazing.target(cow, AnimalSpecies.COW, h.absolutePos(new BlockPos(2, 2, 2)));
            h.assertTrue(target != null, "a starving cow grazes " + c[0]);
            Grazing.consume(cow, target);
            h.assertBlock(soil, b -> b == BtcfBlocks.get(c[1]), () -> c[0] + " becomes " + c[1]);
        }
        h.setBlock(soil, BtcfBlocks.get("grass_slab"));
        h.assertTrue(Grazing.target(cow, AnimalSpecies.COW, h.absolutePos(soil)) != null, "a cow standing in a bottom slab eats it");
        h.setBlock(soil, BtcfBlocks.get("mycelium_slab"));
        Grazing.consume(cow, h.absolutePos(soil));
        h.assertBlock(soil, b -> b == BtcfBlocks.get("dirt_slab"), () -> "mycelium slab becomes dirt slab");
        h.assertTrue(!h.getLevel().getEntitiesOfClass(MushroomCow.class, new AABB(h.absolutePos(P)).inflate(2.0)).isEmpty(),
                "the cow that ate a mycelium slab is a mooshroom");
        h.succeed();
    }

    /**
     * A calf that cannot reach its mother must still stop to eat (BTW 1.0.0). The mother appears only once the calf has
     * started eating, so the calf cannot walk off its grass before it is hungry.
     */
    @GameTest(template = ARENA, batch = OLD, timeoutTicks = 200)
    public static void hungryCalfEatsBeforeFollowingItsMother(GameTestHelper h) {
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 2; z++) h.setBlock(new BlockPos(x, 1, z), x == 0 ? Blocks.GRASS_BLOCK : Blocks.STONE);
        }
        Cow calf = h.spawn(EntityType.COW, new BlockPos(0, 2, 1));
        calf.setBaby(true);
        calf.goalSelector.removeAllGoals(g -> g instanceof RandomStrollGoal);
        double startX = calf.getX();
        h.startSequence()
                .thenWaitUntil(() -> {
                    // a new animal draws its starting hunger on its first tick, so keep it hungry until it starts to eat
                    AnimalEvents.cap(calf).filter(x -> x.hunger.countdown() > 6000).ifPresent(x -> x.hunger.load(0, 6000, 24000));
                    h.assertTrue(calf.goalSelector.getRunningGoals().anyMatch(g -> g.getGoal() instanceof GrazeGoal), "the calf starts to eat");
                })
                .thenExecute(() -> h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(8, 2, 1)).setNoAi(true))
                .thenExecuteAfter(30, () -> {
                    h.assertBlock(new BlockPos(0, 1, 1), b -> b == Blocks.DIRT, () -> "the calf ate the grass");
                    h.assertTrue(Math.abs(calf.getX() - startX) < 1.0, "the calf stayed to eat, moved " + Math.abs(calf.getX() - startX));
                })
                .thenSucceed();
    }

    @GameTest(template = ARENA, batch = OLD)
    public static void beaconMobsObeyTheSpawnRules(GameTestHelper h) {
        BlockPos floor = new BlockPos(2, 1, 2);
        h.setBlock(floor, Blocks.OAK_PLANKS);
        h.assertTrue(BeaconEffects.spawnAntennaMob(h.getLevel(), h.absolutePos(floor.above())) == null, "nothing appears on planks");
        h.setBlock(floor, Blocks.BEDROCK);
        h.assertTrue(BeaconEffects.spawnAntennaMob(h.getLevel(), h.absolutePos(floor.above())) == null, "nothing appears on bedrock");
        h.setBlock(floor, Blocks.STONE);
        Mob mob = BeaconEffects.spawnAntennaMob(h.getLevel(), h.absolutePos(floor.above()));
        h.assertTrue(mob != null, "an Enderman appears on stone");
        mob.discard();
        h.succeed();
    }
}
