package io.github.neworangecatfish.btcf.tinkers;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/** What the GameTests ask of the pickaxe ladder with the real Tinkers' Construct. Each check returns what is wrong. */
public final class LadderChecks {
    private LadderChecks() {}

    /** Head material per rung 1 to 11; rung 12 is btcf's soulforged steel pickaxe. */
    private static final String[] HEADS = {
            "tconstruct:flint", "tconstruct:copper", "tconstruct:bronze", "tconstruct:iron", "btcf:deep_iron", "tconstruct:steel",
            "tconstruct:cobalt", "btcf:mithril", "tconstruct:manyullyn", "btcf:netherite", "btcf:adamantium"};

    /** block to the first rung that gets something from it. */
    private static final Map<String, Integer> NEEDS = new LinkedHashMap<>();

    static {
        String[] t = {"minecraft:copper_ore=1", "btcf:tin_ore=2", "btcf:deepslate_tin_ore=2", "minecraft:iron_ore=3",
                "minecraft:deepslate_iron_ore=3", "btcf:deep_strata_iron_ore=3", "minecraft:deepslate=3",
                "minecraft:deepslate_copper_ore=1",
                "btcf:deep_iron_ore=4", "minecraft:gold_ore=4", "minecraft:deepslate_gold_ore=4", "btcf:deep_strata_gold_ore=4",
                "minecraft:diamond_ore=4", "minecraft:deepslate_diamond_ore=4", "btcf:deep_strata_diamond_ore=4",
                "minecraft:redstone_ore=4", "minecraft:deepslate_redstone_ore=4", "btcf:deep_strata_redstone_ore=4",
                "minecraft:lapis_ore=4", "minecraft:deepslate_lapis_ore=4", "btcf:deep_strata_lapis_ore=4",
                "minecraft:emerald_ore=4", "minecraft:deepslate_emerald_ore=4", "btcf:deep_strata_emerald_ore=4",
                "btcf:nm_steel_ore=11", "btcf:nm_deepslate_steel_ore=11", "btcf:nm_deep_strata_steel_ore=11",
                "btcf:manganese_ore=5", "btcf:deep_strata_stone=5", "minecraft:obsidian=6",
                "tconstruct:cobalt_ore=6", "btcf:mithril_ore=7", "btcf:ardite_ore=8", "minecraft:ancient_debris=9",
                "btcf:adamantium_ore=10", "btcf:nm_undercobble=12"};
        for (String s : t) NEEDS.put(s.split("=")[0], Integer.parseInt(s.split("=")[1]));
    }

    private static Block block(String id) {
        Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        if (b == null || b == Blocks.AIR) throw new IllegalStateException("no block " + id);
        return b;
    }

    private static ItemStack tool(String toolId, String... materials) {
        var item = (IModifiable) ForgeRegistries.ITEMS.getValue(new ResourceLocation(toolId));
        var list = new ArrayList<slimeknights.tconstruct.library.materials.definition.IMaterial>();
        for (String m : materials) list.add(MaterialRegistry.getMaterial(new MaterialId(m)));
        return ToolBuildHandler.buildItemFromMaterials(item,
                MaterialNBT.of(list.toArray(new slimeknights.tconstruct.library.materials.definition.IMaterial[0])));
    }

    private static ItemStack pick(int rung) {
        if (rung == 12) return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf:steel_pickaxe")));
        return tool("tconstruct:pickaxe", HEADS[rung - 1], "tconstruct:wood", "tconstruct:wood");
    }

    private static ServerPlayer player(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-ladder"));
        new ServerGamePacketListenerImpl(server, connection, p);
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(h.absoluteVec(new Vec3(2.5, 1.5, 0.5)));
        p.setOnGround(true);
        return p;
    }

    /** One swing of the block at {@code rel} the way a player does it: left click, then the break. */
    private static void swing(GameTestHelper h, ServerPlayer p, BlockPos rel) {
        BlockPos at = h.absolutePos(rel);
        net.minecraftforge.common.ForgeHooks.onLeftClickBlock(p, at, Direction.NORTH,
                net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK);
        p.gameMode.destroyBlock(at);
    }

    /** The items lying about the block, by name, which are then removed. */
    private static Map<String, Integer> collect(GameTestHelper h, BlockPos rel) {
        Map<String, Integer> got = new java.util.TreeMap<>();
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(4))) {
            got.merge(ForgeRegistries.ITEMS.getKey(e.getItem().getItem()).getPath(), e.getItem().getCount(), Integer::sum);
            e.discard();
        }
        return got;
    }

    /** What a player with the pickaxe of {@code rung} gets from one hit on {@code id}; the block is cleared after. */
    public static List<ItemStack> mine(GameTestHelper h, int rung, String id, BlockPos rel) {
        h.getLevel().setBlock(h.absolutePos(rel), block(id).defaultBlockState(), 2);
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, pick(rung));
        swing(h, p, rel);
        List<ItemStack> got = new ArrayList<>();
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(4))) {
            got.add(e.getItem().copy());
            e.discard();
        }
        h.getLevel().setBlock(h.absolutePos(rel), Blocks.AIR.defaultBlockState(), 2);
        return got;
    }

    /** Every pickaxe against every ladder block: it gets something exactly from its rung on. */
    public static List<String> grid(GameTestHelper h) {
        List<String> bad = new ArrayList<>();
        BlockPos rel = new BlockPos(2, 2, 3);
        for (int rung = 1; rung <= 12; rung++) {
            for (var t : NEEDS.entrySet()) {
                h.getLevel().setBlock(h.absolutePos(rel), block(t.getKey()).defaultBlockState(), 2);
                ServerPlayer p = player(h);
                p.setItemInHand(InteractionHand.MAIN_HAND, pick(rung));
                swing(h, p, rel);
                boolean got = !collect(h, rel).isEmpty();
                if (got != rung >= t.getValue()) bad.add("rung " + rung + (got ? " gets " : " misses ") + t.getKey());
                h.getLevel().setBlock(h.absolutePos(rel), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        return bad;
    }

    /** An iron pickaxe takes a block of stone, deepslate (bronze too) or the deepest rock in 3 hits, same stone out. */
    public static List<String> threeHits(GameTestHelper h) {
        List<String> bad = new ArrayList<>();
        BlockPos rel = new BlockPos(2, 2, 3);
        String[][] cases = {{"minecraft:stone", "4", "stone"}, {"minecraft:deepslate", "3", "deepslate"},
                {"minecraft:deepslate", "4", "deepslate"}, {"btcf:deep_strata_stone", "5", "deep_strata_stone"}};
        for (String[] c : cases) {
            h.getLevel().setBlock(h.absolutePos(rel), block(c[0]).defaultBlockState(), 2);
            ServerPlayer p = player(h);
            p.setItemInHand(InteractionHand.MAIN_HAND, pick(Integer.parseInt(c[1])));
            int hits = 0;
            while (hits < 20 && !h.getLevel().getBlockState(h.absolutePos(rel)).isAir()) {
                swing(h, p, rel);
                hits++;
            }
            Map<String, Integer> got = collect(h, rel);
            String piece = c[2] + "_piece", brick = c[2] + "_brick_piece";
            String what = c[0] + " with rung " + c[1] + ": " + hits + " hits, " + got;
            if (hits != 3) bad.add(what);
            else if (got.getOrDefault(piece, 0) != 3 || got.getOrDefault(brick, 0) != 1 || got.getOrDefault("gravel_pile", 0) != 4) bad.add(what);
        }
        return bad;
    }

    /** A sledge and a vein hammer dig their area on BTW stone and iron ore, and never take what is above their rung. */
    public static List<String> hammers(GameTestHelper h) {
        List<String> bad = new ArrayList<>();
        // {centre, walls, hammer metal, walls left}
        for (String[] c : new String[][] {{"minecraft:stone", "minecraft:stone", "bronze", "0"},
                {"minecraft:iron_ore", "minecraft:iron_ore", "bronze", "0"}, {"minecraft:iron_ore", "minecraft:stone", "bronze", "0"},
                {"minecraft:cobblestone", "minecraft:stone", "iron", "0"}, {"minecraft:iron_ore", "btcf:manganese_ore", "bronze", "8"},
                {"minecraft:stone", "btcf:deep_strata_stone", "bronze", "8"}}) {
            for (int x = 1; x <= 3; x++) for (int y = 2; y <= 4; y++) {
                h.getLevel().setBlock(h.absolutePos(new BlockPos(x, y, 3)), block(x == 2 && y == 3 ? c[0] : c[1]).defaultBlockState(), 2);
            }
            ServerPlayer p = player(h);
            p.setYRot(0);
            p.setXRot(0);
            p.setItemInHand(InteractionHand.MAIN_HAND,
                    tool("tconstruct:sledge_hammer", "tconstruct:" + c[2], "tconstruct:wood", "tconstruct:" + c[2], "tconstruct:" + c[2]));
            swing(h, p, new BlockPos(2, 3, 3));
            int untouched = 0;
            for (int x = 1; x <= 3; x++) for (int y = 2; y <= 4; y++) {
                BlockPos at = h.absolutePos(new BlockPos(x, y, 3));
                if (!(x == 2 && y == 3) && h.getLevel().getBlockState(at).is(block(c[1]))) untouched++;
                h.getLevel().setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            }
            collect(h, new BlockPos(2, 3, 3));
            int want = Integer.parseInt(c[3]);
            if (untouched != want) bad.add(c[0] + " in a wall of " + c[1] + ": " + untouched + " left, expected " + want);
        }
        return bad;
    }

    /** Head stats sit on the ladder, and the upgrades no longer raise a pickaxe. */
    public static List<String> materials() {
        List<String> bad = new ArrayList<>();
        String[] tiers = {"minecraft:stone", "btcf:ladder_copper", "btcf:ladder_bronze", "minecraft:iron", "btcf:ladder_deep_iron",
                "minecraft:diamond", "btcf:ladder_cobalt", "btcf:ladder_mithril", "btcf:ladder_manyullyn", "minecraft:netherite",
                "btcf:ladder_adamantium"};
        int[] uses = {100, 180, 270, 360, 470, 620, 760, 900, 1100, 1350, 1600};
        for (int rung = 1; rung <= 11; rung++) {
            ItemStack s = pick(rung);
            String tier = s.getTag().getCompound("tic_stats").getString("tconstruct:harvest_tier");
            if (!tier.equals(tiers[rung - 1])) bad.add("rung " + rung + " " + HEADS[rung - 1] + " has tier " + tier);
            // the binding adds nothing and the wooden handle scales the head, so compare the head stats themselves
            var head = MaterialRegistry.getInstance().<slimeknights.tconstruct.tools.stats.HeadMaterialStats>getMaterialStats(
                    new MaterialId(HEADS[rung - 1]), slimeknights.tconstruct.tools.stats.HeadMaterialStats.ID);
            if (head.isEmpty() || head.get().durability() != uses[rung - 1]) bad.add(HEADS[rung - 1] + " head uses " + head.map(x -> x.durability()));
        }
        for (String upgrade : new String[] {"tconstruct:diamond", "tconstruct:emerald", "tconstruct:netherite"}) {
            ToolStack t = ToolStack.from(pick(3));
            t.addModifier(new ModifierId(upgrade), 1);
            String tier = t.createStack().getTag().getCompound("tic_stats").getString("tconstruct:harvest_tier");
            if (!tier.equals("btcf:ladder_bronze")) bad.add(upgrade + " raises a bronze pickaxe to " + tier);
        }
        return bad;
    }

    /** The ladder's recipes and ore veins loaded, and Mekanism's tin is gone where Mekanism is. */
    public static List<String> data(MinecraftServer server) {
        List<String> bad = new ArrayList<>();
        List<String> ids = new ArrayList<>(List.of("btcf:ladder/steel", "tconstruct:smeltery/alloys/molten_bronze",
                "tconstruct:smeltery/alloys/molten_manyullyn", "tconstruct:smeltery/alloys/molten_netherite"));
        for (String m : new String[] {"deep_iron", "mithril", "netherite", "adamantium"}) {
            ids.add("btcf:ladder/material_casting/" + m);
            ids.add("btcf:ladder/material_melting/" + m);
        }
        for (String m : new String[] {"deep_iron", "manganese", "mithril", "ardite", "adamantium"}) ids.add("btcf:ladder/melting/" + m + "_raw");
        for (String id : ids) {
            if (server.getRecipeManager().byKey(new ResourceLocation(id)).isEmpty()) bad.add("no recipe " + id);
        }
        var biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        var overworld = features(biomes.getOrThrow(Biomes.PLAINS));
        var nether = features(biomes.getOrThrow(Biomes.NETHER_WASTES));
        for (String f : new String[] {"ladder_tin_small", "ladder_tin_large", "ladder_deep_iron", "ladder_manganese", "ladder_mithril"}) {
            if (!overworld.contains("btcf:" + f)) bad.add("plains has no " + f);
        }
        for (String f : new String[] {"ladder_ardite", "ladder_adamantium", "ladder_debris"}) {
            if (!nether.contains("btcf:" + f)) bad.add("nether wastes has no " + f);
        }
        if (overworld.stream().anyMatch(f -> f.startsWith("mekanism:ore_tin"))) bad.add("Mekanism tin still generates");
        return bad;
    }

    private static List<String> features(net.minecraft.world.level.biome.Biome biome) {
        List<String> out = new ArrayList<>();
        var steps = biome.getGenerationSettings().features();
        if (steps.size() <= GenerationStep.Decoration.UNDERGROUND_ORES.ordinal()) return out;
        for (var holder : steps.get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal())) {
            holder.unwrapKey().ifPresent(k -> out.add(k.location().toString()));
        }
        return out;
    }
}
