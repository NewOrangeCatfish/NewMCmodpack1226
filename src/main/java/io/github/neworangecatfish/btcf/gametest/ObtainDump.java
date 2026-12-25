package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.github.neworangecatfish.btcf.mea.MeaState;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.Direction;
import io.github.neworangecatfish.btcf.worldgen.NightmareEnabledFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

/** The server side of the obtainability check (see {@link ObtainDumpGameTests}). Only facts are written; the walk is in Python. */
final class ObtainDump {
    private static final Logger LOG = LogUtils.getLogger();
    private static final List<String> MODS = List.of("tconstruct", "create", "mekanism", "iceandfire");

    /** The tools every block is broken with. Ids that are not registered are skipped. */
    private static final List<String> TOOLS = List.of("", "btcf:sharp_stone", "btcf:pointy_stick", "btcf:iron_chisel", "btcf:diamond_chisel",
            "minecraft:stone_pickaxe", "minecraft:iron_pickaxe", "minecraft:diamond_pickaxe", "minecraft:netherite_pickaxe",
            "minecraft:stone_axe", "minecraft:iron_axe", "minecraft:diamond_axe", "minecraft:stone_shovel", "minecraft:iron_shovel",
            "minecraft:diamond_shovel", "minecraft:stone_hoe", "minecraft:iron_hoe", "minecraft:diamond_hoe", "minecraft:iron_sword",
            "minecraft:shears", "btcf:steel_pickaxe", "btcf:steel_axe", "btcf:steel_shovel", "btcf:mattock", "btcf:battle_axe",
            // "silk:" means enchanted with Silk Touch
            "silk:minecraft:iron_pickaxe", "silk:minecraft:iron_axe", "silk:minecraft:iron_shovel");

    private final GameTestHelper h;
    private final MinecraftServer server;
    private final ServerLevel level;
    private final FakePlayer player;
    private final BlockPos pos;
    private final JsonArray errors = new JsonArray();
    /** Items that tried to enter the world during the current break or kill. */
    private final List<ItemStack> caught = new ArrayList<>();
    private boolean catching;

    private ObtainDump(GameTestHelper h) {
        this.h = h;
        this.level = h.getLevel();
        this.server = level.getServer();
        this.player = FakePlayerFactory.get(level, new GameProfile(new UUID(0x1218L, 0x0B7AL), "[btcf-obtain]"));
        this.pos = h.absolutePos(new BlockPos(3, 3, 3));
    }

    /** @return null, or why the dump is not usable */
    static String write(GameTestHelper h) {
        try {
            return new ObtainDump(h).run();
        } catch (IOException | RuntimeException e) {
            LOG.error("obtainability dump failed", e);
            return e.toString();
        }
    }

    private String run() throws IOException {
        long t0 = System.nanoTime();
        JsonObject out = new JsonObject();
        JsonArray mods = new JsonArray();
        MODS.stream().filter(m -> ModList.get().isLoaded(m)).forEach(mods::add);
        out.add("mods", mods);
        out.add("items", items());
        out.add("itemTags", tags(BuiltInRegistries.ITEM));
        out.add("blockTags", tags(BuiltInRegistries.BLOCK));
        out.add("fluidTags", tags(BuiltInRegistries.FLUID));
        out.add("entityTags", tags(BuiltInRegistries.ENTITY_TYPE));
        out.add("lootTables", jsonFiles("loot_tables"));
        out.add("trades", jsonFiles("btcf_trades"));
        out.add("toolDefinitions", jsonFiles("tinkering/tool_definitions"));
        out.add("world", world());
        out.add("structures", structures());
        LOG.info("obtain dump: data read in {} ms", (System.nanoTime() - t0) / 1_000_000);

        JsonObject recipeFiles = jsonFiles("recipes");
        List<ItemStack> tools = tools();
        WorldProgressData progress = WorldProgressData.get(server);
        boolean nether = progress.netherReached, wither = progress.witherSummoned, end = progress.endReached, dragon = progress.dragonDefeated;
        Consumer<EntityJoinLevelEvent> listener = this::onJoin;
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, EntityJoinLevelEvent.class, listener);
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() - 1.5);
        BlockState below = level.getBlockState(pos.below());
        try {
            level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 2 | 16);
            JsonObject modes = new JsonObject();
            for (boolean nightmare : new boolean[] {false, true}) {
                NightmareState.forceEnabled(nightmare);
                MeaState.forceEnabled(nightmare);
                NightmareRecipeSwap.sync(server);
                JsonObject mode = new JsonObject();
                mode.add("recipes", recipes(recipeFiles));
                long t = System.nanoTime();
                mode.add("blocks", blocks(tools, nightmare));
                LOG.info("obtain dump: blocks broken (nightmare {}) in {} ms", nightmare, (System.nanoTime() - t) / 1_000_000);
                t = System.nanoTime();
                JsonObject kills = new JsonObject();
                for (boolean late : new boolean[] {false, true}) {
                    progress.netherReached = progress.witherSummoned = progress.endReached = progress.dragonDefeated = late;
                    MeaState.refresh(server);
                    kills.add(late ? "late" : "early", entities());
                }
                progress.netherReached = nether;
                progress.witherSummoned = wither;
                progress.endReached = end;
                progress.dragonDefeated = dragon;
                MeaState.refresh(server);
                mode.add("entities", kills);
                LOG.info("obtain dump: mobs killed (nightmare {}) in {} ms", nightmare, (System.nanoTime() - t) / 1_000_000);
                modes.add(nightmare ? "nightmare" : "plain", mode);
            }
            out.add("modes", modes);
            out.add("uses", hoeUses());
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
            NightmareState.forceEnabled(null);
            MeaState.forceEnabled(null);
            NightmareRecipeSwap.sync(server);
            progress.netherReached = nether;
            progress.witherSummoned = wither;
            progress.endReached = end;
            progress.dragonDefeated = dragon;
            MeaState.refresh(server);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
            level.setBlock(pos.below(), below, 2 | 16);
            player.getInventory().clearContent();
        }
        out.add("errors", errors);

        // The server runs in run/, the checker reads build/obtainable/ in the repo root.
        Path dir = Files.isDirectory(Path.of("..", "build")) ? Path.of("..", "build", "obtainable") : Path.of("obtainable");
        Files.createDirectories(dir);
        Path file = dir.resolve("dump.json");
        Files.writeString(file, new Gson().toJson(out), StandardCharsets.UTF_8);
        LOG.info("obtain dump: {} written in {} ms, {} errors", file.toAbsolutePath().normalize(), (System.nanoTime() - t0) / 1_000_000, errors.size());
        return null;
    }

    /** What using a hoe on the ground throws out (BTW: hemp seeds from grass), by really using one many times. */
    private JsonObject hoeUses() {
        JsonObject out = new JsonObject();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        for (String name : List.of("minecraft:grass_block", "minecraft:dirt", "btcf:loose_dirt", "btcf:loose_sparse_grass")) {
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(name));
            if (block == null || block == Blocks.AIR) continue;
            Set<String> got = new TreeSet<>();
            for (int i = 0; i < 200; i++) {
                ItemStack hoe = new ItemStack(Items.IRON_HOE);
                player.setItemSlot(EquipmentSlot.MAINHAND, hoe);
                level.setBlock(pos, block.defaultBlockState(), 2 | 16);
                caught.clear();
                catching = true;
                hoe.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
                catching = false;
                for (ItemStack s : caught) if (!s.isEmpty()) got.add(id(s.getItem()));
            }
            JsonObject o = new JsonObject();
            o.add("drops", array(got));
            o.addProperty("becomes", id(level.getBlockState(pos).getBlock()));
            out.add(name, o);
        }
        caught.clear();
        return out;
    }

    private void onJoin(EntityJoinLevelEvent e) {
        if (!catching || e.getLevel() != level) return;
        Entity entity = e.getEntity();
        if (entity instanceof ItemEntity item) caught.add(item.getItem().copy());
        e.setCanceled(true);
    }

    private void error(String where, Throwable t) {
        if (errors.size() < 200) errors.add(where + ": " + t);
    }

    private static String id(Item item) {
        return String.valueOf(ForgeRegistries.ITEMS.getKey(item));
    }

    private static String id(Block block) {
        return String.valueOf(ForgeRegistries.BLOCKS.getKey(block));
    }

    private JsonObject items() {
        Set<String> inTab = new TreeSet<>();
        try {
            CreativeModeTabs.tryRebuildTabContents(level.enabledFeatures(), true, level.registryAccess());
            for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
                if (tab.getType() == CreativeModeTab.Type.SEARCH) continue;
                for (ItemStack s : tab.getDisplayItems()) inTab.add(id(s.getItem()));
            }
        } catch (RuntimeException e) {
            error("creative tabs", e);
        }
        Map<String, JsonObject> out = new TreeMap<>();
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            JsonObject o = new JsonObject();
            o.addProperty("tab", inTab.contains(id(item)));
            Block block = Block.byItem(item);
            if (block != Blocks.AIR) o.addProperty("block", id(block));
            o.addProperty("name", item.getDescriptionId());
            try {
                new ItemStack(item).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).ifPresent(f -> {
                    var fluid = f.getFluidInTank(0);
                    if (!fluid.isEmpty()) o.addProperty("fluid", String.valueOf(ForgeRegistries.FLUIDS.getKey(fluid.getFluid())));
                });
                ItemStack rest = new ItemStack(item).getCraftingRemainingItem();
                if (!rest.isEmpty()) o.addProperty("remainder", id(rest.getItem()));
            } catch (RuntimeException e) {
                error("item " + id(item), e);
            }
            out.put(id(item), o);
        }
        JsonObject json = new JsonObject();
        out.forEach(json::add);
        return json;
    }

    private static <T> JsonObject tags(Registry<T> registry) {
        JsonObject out = new JsonObject();
        registry.getTags().forEach(pair -> {
            JsonArray ids = new JsonArray();
            for (Holder<T> holder : pair.getSecond()) holder.unwrapKey().ifPresent(k -> ids.add(k.location().toString()));
            out.add(pair.getFirst().location().toString(), ids);
        });
        return out;
    }

    /** Every {@code data/<ns>/<folder>/**.json} the server sees, keyed {@code ns:path} without folder and extension. */
    private JsonObject jsonFiles(String folder) {
        JsonObject out = new JsonObject();
        var found = server.getResourceManager().listResources(folder, p -> p.getPath().endsWith(".json"));
        for (Map.Entry<ResourceLocation, Resource> e : found.entrySet()) {
            String path = e.getKey().getPath();
            String name = e.getKey().getNamespace() + ":" + path.substring(folder.length() + 1, path.length() - 5);
            try (Reader r = new InputStreamReader(e.getValue().open(), StandardCharsets.UTF_8)) {
                out.add(name, JsonParser.parseReader(r));
            } catch (IOException | RuntimeException ex) {
                error(folder + " " + name, ex);
            }
        }
        return out;
    }

    private JsonObject recipes(JsonObject files) {
        JsonObject out = new JsonObject();
        for (Recipe<?> r : server.getRecipeManager().getRecipes()) {
            String name = r.getId().toString();
            JsonObject o = new JsonObject();
            o.addProperty("type", String.valueOf(BuiltInRegistries.RECIPE_TYPE.getKey(r.getType())));
            o.addProperty("serializer", String.valueOf(BuiltInRegistries.RECIPE_SERIALIZER.getKey(r.getSerializer())));
            if (files.has(name)) o.add("json", files.get(name));
            try {
                ItemStack result = r.getResultItem(server.registryAccess());
                if (!result.isEmpty()) o.addProperty("result", id(result.getItem()));
                JsonArray ings = new JsonArray();
                for (Ingredient ing : r.getIngredients()) {
                    if (ing.isEmpty()) continue;
                    JsonArray options = new JsonArray();
                    for (ItemStack s : ing.getItems()) options.add(id(s.getItem()));
                    ings.add(options);
                }
                o.add("ingredients", ings);
            } catch (RuntimeException e) {
                error("recipe " + name, e);
            }
            out.add(name, o);
        }
        return out;
    }

    private List<ItemStack> tools() {
        List<ItemStack> out = new ArrayList<>();
        for (String entry : TOOLS) {
            boolean silk = entry.startsWith("silk:");
            String name = silk ? entry.substring(5) : entry;
            if (name.isEmpty()) {
                out.add(ItemStack.EMPTY);
                continue;
            }
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(name));
            if (item != null && ForgeRegistries.ITEMS.containsKey(new ResourceLocation(name))) {
                ItemStack stack = new ItemStack(item);
                if (silk) stack.enchant(Enchantments.SILK_TOUCH, 1);
                out.add(stack);
            }
        }
        // Tinkers tools only work with their materials written on them: use the ones the beginner recipes give.
        for (Recipe<?> r : server.getRecipeManager().getRecipes()) {
            if (r.getId().getNamespace().equals("btcf_techtree") && r.getId().getPath().startsWith("tconstruct/beginner_")) {
                out.add(r.getResultItem(server.registryAccess()).copy());
            }
        }
        return out;
    }

    private static String toolKey(ItemStack tool, int index) {
        if (tool.isEmpty()) return "";
        String name = id(tool.getItem());
        if (EnchantmentHelper.getTagEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0) return "silk:" + name;
        if (name.startsWith("tconstruct:") && tool.getTag() != null) {
            ListTag materials = tool.getTag().getList("tic_materials", Tag.TAG_STRING);
            return name + "[" + (materials.isEmpty() ? index : materials.getString(0)) + "]";
        }
        return name;
    }

    /** Default state plus every value of every property, one property at a time (crop ages, door halves, bites, layers). */
    private static List<BlockState> states(Block block) {
        BlockState base = block.defaultBlockState();
        List<BlockState> out = new ArrayList<>();
        out.add(base);
        for (Property<?> p : base.getProperties()) addValues(out, base, p);
        return out;
    }

    private static <T extends Comparable<T>> void addValues(List<BlockState> out, BlockState base, Property<T> p) {
        for (T v : p.getPossibleValues()) {
            BlockState s = base.setValue(p, v);
            if (!out.contains(s)) out.add(s);
        }
    }

    /**
     * For every block: what each tool gets by really breaking it (mixins, break events and loot tables included), which blocks
     * it turns into instead of breaking (BTW chewing), and whether the tool can break it at all.
     */
    private JsonObject blocks(List<ItemStack> tools, boolean ownOnly) {
        JsonObject out = new JsonObject();
        JsonObject lootTables = null;
        for (Block block : ForgeRegistries.BLOCKS.getValues()) {
            if (block == Blocks.AIR) continue;
            String name = id(block);
            if (ownOnly && !name.startsWith("minecraft:") && !name.startsWith("btcf:")) continue;
            JsonObject o = new JsonObject();
            JsonObject drops = new JsonObject();
            Map<String, Set<String>> becomes = new TreeMap<>();
            try {
                boolean random = isRandom(block);
                List<BlockState> states = states(block);
                for (int i = 0; i < tools.size(); i++) {
                    ItemStack tool = tools.get(i);
                    Set<String> got = new TreeSet<>();
                    Set<String> turned = new TreeSet<>();
                    boolean breaks = false;
                    level.random.setSeed((1218L + 31L * i + name.hashCode() * 1000L) * 0x9E3779B97F4A7C15L);
                    for (int s = 0; s < states.size(); s++) {
                        BlockState state = states.get(s);
                        int reps = random && (s == 0 || states.size() <= 8) ? 120 : random ? 12 : 1;
                        for (int n = 0; n < reps; n++) {
                            Boolean broke = breakOnce(state, tool.copy(), got, turned, n == 0 && s == 0);
                            if (broke == null) break;
                            breaks |= broke;
                        }
                    }
                    if (breaks) {
                        JsonArray ids = new JsonArray();
                        got.forEach(ids::add);
                        drops.add(toolKey(tool, i), ids);
                        for (String t : turned) becomes.computeIfAbsent(t, k -> new TreeSet<>()).add(toolKey(tool, i));
                    }
                }
            } catch (RuntimeException | LinkageError e) {
                error("block " + name, e);
            } finally {
                catching = false;
                caught.clear();
            }
            o.add("drops", drops);
            if (!becomes.isEmpty()) {
                JsonObject b = new JsonObject();
                becomes.forEach((target, with) -> b.add(target, array(with)));
                o.add("becomes", b);
            }
            out.add(name, o);
        }
        return out;
    }

    /** True if the block's own loot table rolls dice, so one break does not show everything. */
    private boolean isRandom(Block block) {
        String key = block.getLootTable().toString();
        if (!randomTables.containsKey(key)) {
            ResourceLocation table = block.getLootTable();
            var res = server.getResourceManager().getResource(new ResourceLocation(table.getNamespace(), "loot_tables/" + table.getPath() + ".json"));
            boolean random = false;
            if (res.isPresent()) {
                try (InputStream in = res.get().open()) {
                    String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                    random = text.contains("random_chance") || text.contains("table_bonus") || text.contains("\"weight\"");
                } catch (IOException e) {
                    error("loot table " + key, e);
                }
            }
            randomTables.put(key, random);
        }
        return randomTables.get(key);
    }

    private final Map<String, Boolean> randomTables = new LinkedHashMap<>();

    /** @return null if this tool cannot damage the block at all, else true */
    private Boolean breakOnce(BlockState state, ItemStack tool, Set<String> got, Set<String> becomes, boolean follow) {
        player.getInventory().clearContent();
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, tool);
        level.setBlock(pos, state, 2 | 16);
        player.setOnGround(true);
        if (state.getDestroyProgress(player, level, pos) <= 0.0F) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
            return null;
        }
        caught.clear();
        catching = true;
        Block block = state.getBlock();
        // break it, and keep breaking while it turns into something else (chewed logs, stumps, stone clusters)
        for (int step = 0; step < 12; step++) {
            player.gameMode.destroyBlock(pos);
            BlockState left = level.getBlockState(pos);
            if (left.isAir() || !follow && step > 0) break;
            if (left.getBlock() != block) {
                if (left.getFluidState().isEmpty()) becomes.add(id(left.getBlock()));
                break;
            }
        }
        catching = false;
        for (ItemStack s : caught) if (!s.isEmpty()) got.add(id(s.getItem()));
        caught.clear();
        // anything handed straight to the player
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack s = player.getInventory().getItem(slot);
            if (!s.isEmpty() && s != player.getMainHandItem()) got.add(id(s.getItem()));
        }
        ItemStack held = player.getMainHandItem();
        if (!held.isEmpty() && !tool.isEmpty() && held.getItem() != tool.getItem()) got.add(id(held.getItem()));
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
        level.getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(pos).inflatedBy(2));
        return true;
    }

    /** What each living entity type drops when a player kills it, over many rolls, half of them on fire. */
    private JsonObject entities() {
        JsonObject out = new JsonObject();
        player.getInventory().clearContent();
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES.getValues()) {
            String name = String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(type));
            Set<String> got = new TreeSet<>();
            boolean living = false;
            try {
                level.random.setSeed((1218L + name.hashCode() * 1000L) * 0x9E3779B97F4A7C15L);
                for (int n = 0; n < 300; n++) {
                    Entity entity = type.create(level);
                    if (!(entity instanceof LivingEntity mob) || mob instanceof net.minecraft.world.entity.player.Player) break;
                    living = true;
                    // Scrambled: the first nextInt(8) of neighbouring seeds is nearly the same, so a 1 in 8 drop never showed.
                    mob.getRandom().setSeed(net.minecraft.world.level.levelgen.RandomSupport.mixStafford13(1218L * 31 + name.hashCode() + n));
                    mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                    if (mob instanceof Mob m) {
                        m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null, null);
                    }
                    if (n % 2 == 1) mob.setSecondsOnFire(5);
                    caught.clear();
                    catching = true;
                    mob.tickCount = 100; // setLastHurtByPlayer stores it as the timer: at 0 no drop counts as a player's kill
                    mob.setLastHurtByPlayer(player);
                    mob.setHealth(0.0F);
                    mob.die(level.damageSources().playerAttack(player));
                    catching = false;
                    for (ItemStack s : caught) if (!s.isEmpty()) got.add(id(s.getItem()));
                    mob.discard();
                }
            } catch (RuntimeException | LinkageError e) {
                error("entity " + name, e);
            } finally {
                catching = false;
                caught.clear();
            }
            if (living) {
                JsonArray ids = new JsonArray();
                got.forEach(ids::add);
                out.add(name, ids);
            }
        }
        return out;
    }

    /** Per dimension: blocks world generation places (features and terrain), feature types, structures and natural spawns. */
    private JsonObject world() {
        JsonObject out = new JsonObject();
        var access = server.registryAccess();
        var ops = RegistryOps.create(JsonOps.INSTANCE, access);
        Registry<Biome> biomes = access.registryOrThrow(Registries.BIOME);
        for (String dim : new String[] {"overworld", "nether", "end"}) {
            var tag = dim.equals("overworld") ? BiomeTags.IS_OVERWORLD : dim.equals("nether") ? BiomeTags.IS_NETHER : BiomeTags.IS_END;
            Set<String> blocks = new TreeSet<>();
            // placed only when Nightmare Mode is on (the btcf:nightmare_enabled placement filter)
            Set<String> nightmareBlocks = new TreeSet<>();
            Set<String> features = new TreeSet<>();
            Set<String> spawns = new TreeSet<>();
            Set<String> structures = new TreeSet<>();
            Set<String> biomeIds = new TreeSet<>();
            for (Holder.Reference<Biome> biome : biomes.holders().toList()) {
                if (!biome.is(tag)) continue;
                biomeIds.add(biome.key().location().toString());
                for (MobCategory category : MobCategory.values()) {
                    for (var spawn : biome.value().getMobSettings().getMobs(category).unwrap()) {
                        spawns.add(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(spawn.type)));
                    }
                }
                List<HolderSet<PlacedFeature>> steps = biome.value().getGenerationSettings().features();
                for (int step = 0; step < steps.size() && step < GenerationStep.Decoration.values().length; step++) {
                    for (Holder<PlacedFeature> placed : steps.get(step)) {
                        try {
                            boolean gated = placed.value().placement().stream().anyMatch(m -> m instanceof NightmareEnabledFilter);
                            placed.value().feature().value().getFeatures().forEach(cf -> {
                                features.add(String.valueOf(ForgeRegistries.FEATURES.getKey(cf.feature())));
                                encode(ConfiguredFeature.DIRECT_CODEC, ops, cf, gated ? nightmareBlocks : blocks);
                            });
                        } catch (RuntimeException e) {
                            error("feature in " + biome.key().location(), e);
                        }
                    }
                }
            }
            var noise = access.registryOrThrow(Registries.NOISE_SETTINGS).get(new ResourceLocation(dim));
            if (noise != null) encode(NoiseGeneratorSettings.DIRECT_CODEC, ops, noise, blocks);
            var structureRegistry = access.registryOrThrow(Registries.STRUCTURE);
            structureRegistry.holders().forEach(s -> {
                if (s.value().biomes().stream().anyMatch(b -> b.is(tag))) structures.add(s.key().location().toString());
            });
            JsonObject d = new JsonObject();
            d.add("biomes", array(biomeIds));
            d.add("blocks", array(blocks));
            d.add("nightmare_blocks", array(nightmareBlocks));
            d.add("features", array(features));
            d.add("spawns", array(spawns));
            d.add("structures", array(structures));
            out.add(dim, d);
        }
        return out;
    }

    private <T> void encode(Codec<T> codec, com.mojang.serialization.DynamicOps<JsonElement> ops, T value, Set<String> blocks) {
        codec.encodeStart(ops, value).resultOrPartial(msg -> error("encode", new IllegalStateException(msg))).ifPresent(json -> names(json, blocks));
    }

    /** Block states are written as {"Name": "ns:path"} objects (fluid states too, their names are block or fluid ids). */
    private static void names(JsonElement json, Set<String> out) {
        if (json.isJsonObject()) {
            for (var e : json.getAsJsonObject().entrySet()) {
                if (e.getKey().equals("Name") && e.getValue().isJsonPrimitive()) out.add(e.getValue().getAsString());
                else names(e.getValue(), out);
            }
        } else if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(j -> names(j, out));
        }
    }

    private static JsonArray array(Collection<String> values) {
        JsonArray a = new JsonArray();
        values.forEach(a::add);
        return a;
    }

    /** The blocks and chest loot tables inside each structure template file. */
    private JsonObject structures() {
        JsonObject out = new JsonObject();
        var found = server.getResourceManager().listResources("structures", p -> p.getPath().endsWith(".nbt"));
        for (Map.Entry<ResourceLocation, Resource> e : found.entrySet()) {
            String path = e.getKey().getPath();
            String name = e.getKey().getNamespace() + ":" + path.substring("structures/".length(), path.length() - 4);
            try (InputStream in = e.getValue().open()) {
                CompoundTag root = NbtIo.readCompressed(in);
                Set<String> blocks = new TreeSet<>();
                Set<String> loot = new TreeSet<>();
                ListTag palette = root.getList("palette", Tag.TAG_COMPOUND);
                if (root.contains("palettes")) {
                    ListTag palettes = root.getList("palettes", Tag.TAG_LIST);
                    if (!palettes.isEmpty()) palette = palettes.getList(0);
                }
                for (int i = 0; i < palette.size(); i++) blocks.add(palette.getCompound(i).getString("Name"));
                ListTag placed = root.getList("blocks", Tag.TAG_COMPOUND);
                for (int i = 0; i < placed.size(); i++) {
                    CompoundTag nbt = placed.getCompound(i).getCompound("nbt");
                    if (nbt.contains("LootTable")) loot.add(nbt.getString("LootTable"));
                }
                JsonObject o = new JsonObject();
                o.add("blocks", array(blocks));
                o.add("loot", array(loot));
                out.add(name, o);
            } catch (IOException | RuntimeException ex) {
                error("structure " + name, ex);
            }
        }
        return out;
    }
}
