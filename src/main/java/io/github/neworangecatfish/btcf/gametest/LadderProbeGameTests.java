package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.MiningChargeEntity;
import io.github.neworangecatfish.btcf.item.ToolKinds;
import io.github.neworangecatfish.btcf.machine.DispenserRules;
import io.github.neworangecatfish.btcf.tinkers.TinkersChecks;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Probe for the pickaxe ladder review (research only, not for dev): measures ways to skip a mining step with the real
 * mods. Every test only logs lines starting with LADDERPROBE and succeeds.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class LadderProbeGameTests {
    private static final String BATCH = "ladderProbe";

    private static void log(String s) {
        System.out.println("LADDERPROBE " + s);
    }

    private static boolean all() {
        return ModList.get().isLoaded("tconstruct") && ModList.get().isLoaded("create") && ModList.get().isLoaded("mekanism");
    }

    private static Block block(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
    }

    private static String key(ItemStack s) {
        String out = String.valueOf(ForgeRegistries.ITEMS.getKey(s.getItem()));
        CompoundTag t = s.getTag();
        if (t != null) {
            if (t.contains("Material")) out += "[" + t.getString("Material") + "]";
            if (t.contains("tic_materials")) {
                ListTag m = t.getList("tic_materials", Tag.TAG_STRING);
                out += "[" + (m.isEmpty() ? "" : m.getString(0)) + "]";
            }
        }
        return out;
    }

    private static String canHarvest(ItemStack tool) {
        StringBuilder b = new StringBuilder("level " + ToolKinds.level(tool) + " harvests:");
        for (String id : new String[] {"minecraft:iron_ore", "minecraft:gold_ore", "minecraft:obsidian",
                "minecraft:ancient_debris", "tconstruct:cobalt_ore"}) {
            b.append(' ').append(id.substring(id.indexOf(':') + 1)).append('=').append(tool.isCorrectToolForDrops(block(id).defaultBlockState()));
        }
        return b.toString();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void zombieVillagerGear(GameTestHelper h) {
        if (!all()) {
            h.succeed();
            return;
        }
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(0, 1, 0));
        for (EntityType<? extends Mob> type : List.of(EntityType.ZOMBIE_VILLAGER, EntityType.VINDICATOR)) {
            for (MobSpawnType reason : List.of(MobSpawnType.STRUCTURE, MobSpawnType.NATURAL)) {
                int n = 3000, got = 0;
                ItemStack sample = ItemStack.EMPTY;
                String chance = "";
                for (int i = 0; i < n; i++) {
                    Mob mob = type.create(level);
                    mob.moveTo(pos.getX(), pos.getY(), pos.getZ());
                    ForgeEventFactory.onFinalizeSpawn(mob, level, level.getCurrentDifficultyAt(pos), reason, null, null);
                    ItemStack held = mob.getMainHandItem();
                    if (key(held).startsWith("tconstruct:war_pick")) {
                        got++;
                        sample = held.copy();
                        CompoundTag saved = mob.saveWithoutId(new CompoundTag());
                        chance = String.valueOf(saved.get("HandDropChances"));
                    }
                    mob.discard();
                }
                log("gear " + EntityType.getKey(type) + " " + reason + ": war_pick " + got + "/" + n + " dropChance " + chance);
                if (!sample.isEmpty()) log("gear sample " + key(sample) + " " + canHarvest(sample) + " maxDamage " + sample.getMaxDamage());
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void lootRolls(GameTestHelper h) {
        if (!all()) {
            h.succeed();
            return;
        }
        ServerLevel level = h.getLevel();
        Vec3 at = Vec3.atCenterOf(h.absolutePos(new BlockPos(0, 1, 0)));
        String[] tables = {"minecraft:gameplay/piglin_bartering", "minecraft:chests/abandoned_mineshaft",
                "minecraft:chests/woodland_mansion", "minecraft:chests/pillager_outpost", "minecraft:chests/bastion_treasure"};
        Mob piglin = EntityType.PIGLIN.create(level);
        piglin.moveTo(at);
        for (String id : tables) {
            int n = 20000;
            Map<String, Integer> count = new TreeMap<>();
            ItemStack pickHead = ItemStack.EMPTY;
            var table = level.getServer().getLootData().getLootTable(new ResourceLocation(id));
            for (int i = 0; i < n; i++) {
                LootParams params = id.endsWith("bartering")
                        ? new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, piglin).create(LootContextParamSets.PIGLIN_BARTER)
                        : new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at).create(LootContextParamSets.CHEST);
                for (ItemStack s : table.getRandomItems(params)) {
                    String k = key(s);
                    if (k.contains("war_pick") || k.contains("_head[") || k.startsWith("tconstruct:pick") || k.contains("_plating[") || k.contains("plate_")) {
                        count.merge(k, 1, Integer::sum);
                    }
                }
            }
            log("loot " + id + " per " + n + ": " + count);
        }
        piglin.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void breakingWithoutAPick(GameTestHelper h) {
        if (!all()) {
            h.succeed();
            return;
        }
        ServerLevel level = h.getLevel();
        BlockPos rel = new BlockPos(1, 1, 1);
        BlockPos pos = h.absolutePos(rel);
        var player = FakePlayerFactory.getMinecraft(level);
        ItemStack flint = TinkersChecks.tool("tconstruct:pickaxe", "tconstruct:flint");
        ItemStack disassembler = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("mekanism", "atomic_disassembler")));
        for (String id : new String[] {"minecraft:iron_ore", "minecraft:gold_ore", "minecraft:ancient_debris",
                "tconstruct:cobalt_ore", "tconstruct:steel_cluster", "create:crimsite", "mekanism:tin_ore", "btcf:nm_steel_ore"}) {
            BlockState state = block(id).defaultBlockState();
            h.setBlock(rel, state);
            StringBuilder b = new StringBuilder(id);
            b.append(" noToolDrops=").append(Block.getDrops(state, level, pos, null).stream().map(LadderProbeGameTests::key).toList());
            player.setItemInHand(InteractionHand.MAIN_HAND, flint);
            b.append(" flintCanHarvest=").append(state.canHarvestBlock(level, pos, player));
            b.append(" flintDrops=").append(Block.getDrops(state, level, pos, null, player, flint).stream().map(LadderProbeGameTests::key).toList());
            b.append(" disassemblerCorrect=").append(disassembler.isCorrectToolForDrops(state));
            var taken = DispenserRules.retrieved(level, pos, state);
            b.append(" dispenserTakes=").append(taken == null ? "nothing" : taken.stream().map(LadderProbeGameTests::key).toList());
            b.append(" blast=").append(state.getBlock().getExplosionResistance());
            log("break " + b);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.setBlock(rel, Blocks.AIR);
        h.succeed();
    }

    /** The real mining charge and a real TNT-type explosion next to each ore; logs what lies around afterwards. */
    @GameTest(template = "arena", batch = BATCH + "Blast", timeoutTicks = 100)
    public static void blasts(GameTestHelper h) {
        if (!all()) {
            h.succeed();
            return;
        }
        ServerLevel level = h.getLevel();
        String[] ores = {"minecraft:iron_ore", "minecraft:gold_ore", "tconstruct:cobalt_ore", "minecraft:ancient_debris"};
        for (String id : ores) {
            for (String kind : new String[] {"miningCharge", "tnt"}) {
                BlockPos rel = new BlockPos(3, 2, 3);
                BlockPos pos = h.absolutePos(rel);
                h.setBlock(rel, block(id));
                AABB box = new AABB(pos).inflate(12);
                level.getEntitiesOfClass(ItemEntity.class, box).forEach(ItemEntity::discard);
                if (kind.equals("tnt")) {
                    level.explode(null, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 4.0F, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
                } else {
                    MiningChargeEntity.explode(level, Vec3.atCenterOf(pos.above()), Direction.DOWN);
                }
                boolean gone = !h.getBlockState(rel).is(block(id));
                log("blast " + kind + " " + id + " destroyed=" + gone + " dropped="
                        + level.getEntitiesOfClass(ItemEntity.class, box).stream().map(e -> key(e.getItem()) + "x" + e.getItem().getCount()).toList());
                level.getEntitiesOfClass(ItemEntity.class, box).forEach(ItemEntity::discard);
                h.setBlock(rel, Blocks.AIR);
            }
        }
        h.succeed();
    }

    private static void drill(GameTestHelper h, String ore) {
        if (!all()) {
            h.succeed();
            return;
        }
        BlockPos target = new BlockPos(2, 1, 2);
        BlockPos drill = target.above();
        h.setBlock(target.below(), Blocks.STONE);
        h.setBlock(target, block(ore));
        h.setBlock(drill, block("create:mechanical_drill").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        h.setBlock(drill.above(), RealModTestSupport.motor(Direction.DOWN));
        var motor = h.getBlockEntity(drill.above());
        CompoundTag nbt = motor.saveWithoutMetadata();
        nbt.putInt("ScrollValue", 256);
        motor.load(nbt);
        motor.setChanged();
        h.runAfterDelay(20, () -> log("drill speed " + h.getBlockEntity(drill).saveWithoutMetadata().getFloat("Speed")));
        h.runAfterDelay(590, () -> {
            log("drill " + ore + " broken=" + !h.getBlockState(target).is(block(ore)) + " dropped="
                    + h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(target)).inflate(3)).stream()
                            .map(e -> key(e.getItem()) + "x" + e.getItem().getCount()).toList());
            h.succeed();
        });
    }

    @GameTest(template = "arena", batch = BATCH + "DrillDebris", timeoutTicks = 650)
    public static void drillOnDebris(GameTestHelper h) {
        drill(h, "minecraft:ancient_debris");
    }

    @GameTest(template = "arena", batch = BATCH + "DrillCobalt", timeoutTicks = 650)
    public static void drillOnCobalt(GameTestHelper h) {
        drill(h, "tconstruct:cobalt_ore");
    }

    @GameTest(template = "arena", batch = BATCH + "DrillObsidian", timeoutTicks = 650)
    public static void drillOnObsidian(GameTestHelper h) {
        drill(h, "minecraft:obsidian");
    }

    @GameTest(template = "arena", batch = BATCH + "DrillSteelOre", timeoutTicks = 650)
    public static void drillOnSteelOre(GameTestHelper h) {
        drill(h, "btcf:nm_steel_ore");
    }

    /** The silk touch path: what a Tinkers pickaxe of each tier with the silky modifier gets out of the ore. */
    @GameTest(template = "empty", batch = BATCH)
    public static void meltingLootGear(GameTestHelper h) {
        if (!all()) {
            h.succeed();
            return;
        }
        var recipes = h.getLevel().getServer().getRecipeManager().getRecipes();
        for (var r : recipes) {
            String id = r.getId().toString();
            if (id.startsWith("tconstruct:tools/materials/melting/")) {
                String m = id.substring(id.lastIndexOf('/') + 1);
                if (List.of("ancient", "cobalt", "steel", "manyullyn", "iron").contains(m)) log("melting part recipe " + id);
            }
        }
        h.succeed();
    }
}
