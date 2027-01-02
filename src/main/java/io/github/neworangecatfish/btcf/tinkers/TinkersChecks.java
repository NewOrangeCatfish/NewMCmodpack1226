package io.github.neworangecatfish.btcf.tinkers;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.IMaterial;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.stats.IMaterialStats;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.tools.stats.HeadMaterialStats;

/**
 * What the GameTests (and a human with the real mods in {@code run/mods}) can ask about the Tinkers side of btcf. Each
 * method returns a list of problems, empty when everything is as expected. Loaded only when Tinkers' Construct is loaded.
 */
public final class TinkersChecks {
    private TinkersChecks() {}

    /** Log lines with the numbers that were measured, for the thread report. */
    public static final List<String> MEASURED = new ArrayList<>();

    public static List<String> registered() {
        List<String> bad = new ArrayList<>();
        for (String n : List.of("shovel", "shovel_head", "shovel_head_cast", "shovel_head_sand_cast", "shovel_head_red_sand_cast")) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, n));
            if (item == null || item == Items.AIR) bad.add("item btcf:" + n + " is not registered");
        }
        if (!TinkersRegistry.SHOVEL_DEFINITION.isDataLoaded()) bad.add("tool definition btcf:shovel has no data (data/btcf/tinkering/tool_definitions/shovel.json not read)");
        return bad;
    }

    /** Builds shovels of a few materials and measures them; a shovel must dig dirt faster than bare hands and have durability. */
    public static List<String> shovelStats() {
        List<String> bad = new ArrayList<>();
        if (!MaterialRegistry.isFullyLoaded()) {
            bad.add("MaterialRegistry is not fully loaded");
            return bad;
        }
        for (String m : List.of("tconstruct:flint", "tconstruct:rock", "tconstruct:iron", "btcf:nm_blood")) {
            IMaterial head = MaterialRegistry.getMaterial(new MaterialId(m));
            IMaterial wood = MaterialRegistry.getMaterial(new MaterialId("tconstruct:wood"));
            if (head == IMaterial.UNKNOWN) {
                bad.add("material " + m + " is unknown");
                continue;
            }
            ItemStack shovel = ToolBuildHandler.buildItemFromMaterials(TinkersRegistry.SHOVEL.get(), MaterialNBT.of(head, wood, wood));
            ToolStack tool = ToolStack.from(shovel);
            float durability = tool.getStats().get(ToolStats.DURABILITY);
            float speed = tool.getStats().get(ToolStats.MINING_SPEED);
            float damage = tool.getStats().get(ToolStats.ATTACK_DAMAGE);
            float dirt = shovel.getDestroySpeed(Blocks.DIRT.defaultBlockState());
            float stone = shovel.getDestroySpeed(Blocks.STONE.defaultBlockState());
            MEASURED.add(String.format("shovel head=%s: durability %.0f, mining speed %.2f, attack %.2f, dirt dig speed %.2f, stone dig speed %.2f",
                    m, durability, speed, damage, dirt, stone));
            if (durability <= 0) bad.add(m + " shovel has no durability");
            if (dirt <= 1.0f) bad.add(m + " shovel does not dig dirt faster than a hand (" + dirt + ")");
            if (stone > 1.0f) bad.add(m + " shovel digs stone fast (" + stone + "), it is not a pickaxe");
        }
        return bad;
    }


    /** Owner rules in the tech tree data pack that only a real Tinkers can confirm (the pack files are merged by Tinkers' loaders). */
    public static List<String> techTreeMaterialRules() {
        List<String> bad = new ArrayList<>();
        var reg = MaterialRegistry.getInstance();
        if (reg.getMaterialStats(new MaterialId("tconstruct:wood"), HeadMaterialStats.ID).isPresent()) bad.add("wood still has head stats (owner: no wooden heads)");
        if (reg.getMaterialStats(new MaterialId("tconstruct:wood"), slimeknights.tconstruct.tools.stats.HandleMaterialStats.ID).isEmpty()) bad.add("wood lost its handle stats");
        IMaterial copper = MaterialRegistry.getMaterial(new MaterialId("tconstruct:copper"));
        if (copper == IMaterial.UNKNOWN || copper.isCraftable()) bad.add("copper must exist and not be craftable at the part builder");
        IMaterial cactus = MaterialRegistry.getMaterial(new MaterialId("tconstruct:cactus"));
        if (cactus != IMaterial.UNKNOWN && !(cactus.isHidden() && !cactus.isCraftable())) bad.add("cactus must be hidden and not craftable");
        IMaterial rock = MaterialRegistry.getMaterial(new MaterialId("tconstruct:rock"));
        if (rock == IMaterial.UNKNOWN) bad.add("stone (rock) material is missing");
        return bad;
    }

    /**
     * The seared smeltery can be built (no override on its controller and tanks) but lava is a slow, hungry fuel; the foundry
     * controller and scorched tanks stay off. Reads what Tinkers' own recipe manager and fuel lookup really loaded.
     */
    public static List<String> smelteryRules(MinecraftServer server) {
        List<String> bad = new ArrayList<>();
        var rm = server.getRecipeManager();
        for (String id : List.of("smeltery/casting/seared/smeltery_controller", "smeltery/seared/fuel_tank", "smeltery/seared/ingot_tank", "smeltery/seared/seared_casting_tank")) {
            if (rm.byKey(new ResourceLocation("tconstruct", id)).isEmpty()) bad.add("recipe tconstruct:" + id + " should be loaded (smeltery allowed)");
        }
        for (String id : List.of("smeltery/casting/scorched/foundry_controller", "smeltery/scorched/fuel_tank", "smeltery/scorched/ingot_tank", "smeltery/scorched/proxy_tank")) {
            if (rm.byKey(new ResourceLocation("tconstruct", id)).isPresent()) bad.add("recipe tconstruct:" + id + " should be off (foundry gated)");
        }
        var fuel = slimeknights.tconstruct.library.recipe.fuel.MeltingFuelLookup.findFuel(Fluids.LAVA);
        if (fuel == null) {
            bad.add("lava is not a smeltery fuel at all");
            return bad;
        }
        MEASURED.add(String.format("smeltery lava fuel: rate %d, duration %d per %d mB, temperature %d", fuel.getRate(), fuel.getDuration(), fuel.getAmount(Fluids.LAVA), fuel.getTemperature()));
        if (fuel.getRate() != 6) bad.add("lava rate " + fuel.getRate() + ", expected 6 (pack override not applied)");
        if (fuel.getDuration() != 50) bad.add("lava duration " + fuel.getDuration() + ", expected 50");
        if (fuel.getTemperature() != 1000) bad.add("lava temperature " + fuel.getTemperature());
        return bad;
    }

    /** The blood material carries the stats of the old blood tools: 1200 uses, speed 8, +3 damage, level 3 (diamond). */
    public static List<String> bloodMaterial() {
        List<String> bad = new ArrayList<>();
        MaterialId id = new MaterialId("btcf:nm_blood");
        if (MaterialRegistry.getMaterial(id) == IMaterial.UNKNOWN) {
            bad.add("material btcf:nm_blood is not loaded");
            return bad;
        }
        Optional<HeadMaterialStats> head = MaterialRegistry.getInstance().<HeadMaterialStats>getMaterialStats(id, HeadMaterialStats.ID);
        if (head.isEmpty()) {
            bad.add("blood has no head stats");
            return bad;
        }
        HeadMaterialStats s = head.get();
        MEASURED.add(String.format("blood head stats: durability %d, mining speed %.1f, attack %.1f, tier level %d", s.durability(), s.miningSpeed(), s.attack(), s.tier().getLevel()));
        if (s.durability() != 1200) bad.add("blood durability " + s.durability());
        if (s.miningSpeed() != 8.0f) bad.add("blood mining speed " + s.miningSpeed());
        if (s.attack() != 3.0f) bad.add("blood attack " + s.attack());
        if (s.tier().getLevel() != 3) bad.add("blood tier level " + s.tier().getLevel());
        return bad;
    }

    /** Dragon bone material exists only with Ice and Fire; it has no head stats (no dragon bone tool heads) but does have bone-tier handle stats. */
    public static List<String> dragonBoneMaterial() {
        List<String> bad = new ArrayList<>();
        boolean iaf = ModList.get().isLoaded("iceandfire");
        MaterialId id = new MaterialId("btcf:dragon_bone");
        boolean there = MaterialRegistry.getMaterial(id) != IMaterial.UNKNOWN;
        if (there != iaf) bad.add("dragon bone material present=" + there + " but Ice and Fire loaded=" + iaf);
        if (!there) return bad;
        // owner: dragon bone is for the club and bone-tier parts, never tool heads (no dragon bone pickaxe, axe, shovel or blade)
        if (MaterialRegistry.getInstance().getMaterialStats(id, HeadMaterialStats.ID).isPresent()) bad.add("dragon bone must have no head stats");
        Optional<IMaterialStats> dragon = MaterialRegistry.getInstance().getMaterialStats(id, slimeknights.tconstruct.tools.stats.HandleMaterialStats.ID);
        Optional<IMaterialStats> bone = MaterialRegistry.getInstance().getMaterialStats(new MaterialId("tconstruct:bone"), slimeknights.tconstruct.tools.stats.HandleMaterialStats.ID);
        if (dragon.isEmpty() || bone.isEmpty()) {
            bad.add("dragon bone or bone handle stats missing");
            return bad;
        }
        MEASURED.add("dragon bone has handle stats and no head stats");
        return bad;
    }

    /** Recipes of this package and the beginner recipes of the tech tree pack must exist in the recipe manager. */
    public static List<String> recipes(MinecraftServer server) {
        List<String> bad = new ArrayList<>();
        var rm = server.getRecipeManager();
        List<String> ids = new ArrayList<>(List.of(
                "btcf_tinkers:tools/shovel_head_builder", "btcf_tinkers:tools/shovel_building",
                "btcf_tinkers:tools/casting/shovel_head_composite", "btcf_tinkers:tools/casting/shovel_head_sand_cast", "btcf_tinkers:tools/casting/shovel_head_gold_cast",
                "btcf_tinkers:casts/gold/shovel_head",
                "btcf_tinkers:casts/sand/molding/shovel_head", "btcf_tinkers:casts/sand/builder_cast/shovel_head", "btcf_tinkers:casts/sand/builder_block/shovel_head",
                "btcf_tinkers:casts/red_sand/molding/shovel_head", "btcf_tinkers:casts/red_sand/builder_cast/shovel_head", "btcf_tinkers:casts/red_sand/builder_block/shovel_head",
                "btcf_tinkers:materials/nm_blood_ingot",
                "btcf_techtree:tconstruct/material_rock_loose_cobblestone", "btcf_techtree:tconstruct/material_rock_sharp_stone", "btcf_techtree:tconstruct/material_rock_stone_piece",
                "btcf_techtree:tconstruct/beginner_flint_shovel", "btcf_techtree:tconstruct/beginner_stone_shovel"));
        if (ModList.get().isLoaded("iceandfire")) {
            ids.add("btcf_tinkers:materials/dragon_bone");
            ids.add("btcf:dragon_bone_club");
        }
        for (String id : ids) {
            if (rm.byKey(new ResourceLocation(id)).isEmpty()) bad.add("recipe " + id + " is not loaded");
        }
        return bad;
    }

    /**
     * The 2x2 beginner recipes write {@code tic_materials} into the result. This crafts one from flint and sticks and asks
     * Tinkers to read the stack back: the guess in tools/techtree_v2.py is right if the materials come back as written.
     */
    public static List<String> beginnerRecipes(Level level, String recipeSuffix, Item headIgnored, String resultId, String expectHead) {
        List<String> bad = new ArrayList<>();
        var rm = level.getServer().getRecipeManager();
        var recipe = rm.byKey(new ResourceLocation("btcf_techtree", "tconstruct/" + recipeSuffix));
        if (recipe.isEmpty()) {
            bad.add("recipe btcf_techtree:tconstruct/" + recipeSuffix + " is not loaded");
            return bad;
        }
        ItemStack out = recipe.get().getResultItem(level.registryAccess());
        if (!String.valueOf(ForgeRegistries.ITEMS.getKey(out.getItem())).equals(resultId)) {
            bad.add("recipe result is " + ForgeRegistries.ITEMS.getKey(out.getItem()) + ", expected " + resultId);
            return bad;
        }
        // the stack comes out of the recipe uninitialised: Tinkers fills the stats on first use (onCraftedBy / inventory tick)
        if (out.getItem() instanceof IModifiable modifiable) {
            ToolStack.ensureInitialized(out, modifiable.getToolDefinition());
        }
        ToolStack tool = ToolStack.from(out);
        var mats = tool.getMaterials();
        MEASURED.add("beginner recipe " + recipeSuffix + " result materials: " + mats.getList() + " durability " + tool.getStats().get(ToolStats.DURABILITY));
        if (mats.size() != 3 || !mats.get(0).getId().toString().equals(expectHead) || !mats.get(1).getId().toString().equals("tconstruct:wood")) {
            bad.add("materials of " + recipeSuffix + " read back as " + mats.getList());
        }
        if (tool.getStats().get(ToolStats.DURABILITY) <= 1) bad.add(recipeSuffix + " result has no durability after initialising");
        return bad;
    }


    /** A real three part Tinkers tool ({@code head}, then wood for the other two parts), stats filled in. */
    public static ItemStack tool(String toolId, String head) {
        var item = (IModifiable) net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(toolId));
        IMaterial wood = MaterialRegistry.getMaterial(new MaterialId("tconstruct:wood"));
        return ToolBuildHandler.buildItemFromMaterials(item, MaterialNBT.of(MaterialRegistry.getMaterial(new MaterialId(head)), wood, wood));
    }

    /** The same tool with one level of a Tinkers modifier on it, such as Smite. */
    public static ItemStack withModifier(ItemStack stack, String modifier) {
        ToolStack tool = ToolStack.copyFrom(stack);
        tool.addModifier(new slimeknights.tconstruct.library.modifiers.ModifierId(modifier), 1);
        return tool.createStack();
    }

    /** Whether Tinkers counts the tool as broken. */
    public static boolean broken(ItemStack stack) {
        return ToolStack.from(stack).isBroken();
    }

    /** True when no Tinkers equipment replacement is left for piglins (the only one handed them a Battlesign, a shield). */
    public static boolean piglinsCarryNothing() {
        try {
            var field = slimeknights.tconstruct.library.json.loot.equipment.MobEquipmentManager.class.getDeclaredField("INSTANCE");
            field.setAccessible(true);
            var manager = (slimeknights.tconstruct.library.json.loot.equipment.MobEquipmentManager) field.get(null);
            return manager.get(net.minecraft.world.entity.EntityType.PIGLIN).isEmpty();
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
