package io.github.neworangecatfish.btcf.laddertest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.IMaterial;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.recipe.casting.material.MaterialCastingLookup;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.part.IToolPart;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.tools.stats.HeadMaterialStats;

/** TEST BRANCH ONLY. Runs the proposed ladder in real Tinkers with a real server player. Loaded only with Tinkers. */
public final class LadderChecks {
    private LadderChecks() {}

    public static final List<String> LOG = new ArrayList<>();

    /** Step 1 to 11 are Tinkers pickaxes with that head; step 12 is btcf's own soulforged steel pickaxe. */
    public static final String[][] STEPS = {
            {"flint", "tconstruct:flint"}, {"copper", "tconstruct:copper"}, {"bronze", "tconstruct:bronze"},
            {"iron", "tconstruct:iron"}, {"deep iron", "btcf:ladder_deep_iron"}, {"steel", "tconstruct:steel"},
            {"cobalt", "tconstruct:cobalt"}, {"mithril", "btcf:ladder_mithril"}, {"manyullyn", "tconstruct:manyullyn"},
            {"netherite", "btcf:ladder_netherite"}, {"adamantium", "btcf:ladder_adamantium"}, {"soulforged", null}};

    /** block, first step that must get it, whether it must be got by hammers too. */
    public static final Map<String, Integer> TARGETS = new LinkedHashMap<>();

    static {
        String[] t = {"minecraft:copper_ore=1", "btcf:ladder_tin_ore=2", "minecraft:iron_ore=3", "minecraft:deepslate=3",
                "btcf:ladder_deep_iron_ore=4", "minecraft:gold_ore=4", "btcf:ladder_manganese_ore=5", "btcf:deep_strata_stone=5",
                "minecraft:obsidian=6", "tconstruct:cobalt_ore=6", "btcf:ladder_mithril_ore=7", "btcf:ladder_ardite_ore=8",
                "minecraft:ancient_debris=9", "btcf:ladder_adamantium_ore=10", "btcf:nm_undercobble=12",
                // BTW's own ores, for the leak check: diamond needs an iron pickaxe, the deep strata ores sit in the deepest rock
                "minecraft:diamond_ore=4", "minecraft:deepslate_iron_ore=3", "btcf:deep_strata_iron_ore=3",
                "btcf:deep_strata_gold_ore=4"};
        for (String s : t) TARGETS.put(s.split("=")[0], Integer.parseInt(s.split("=")[1]));
    }

    public static ServerPlayer player(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-ladder"));
        new ServerGamePacketListenerImpl(server, conn, p);
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(h.absoluteVec(new Vec3(1.5, 1, 1.5)));
        p.setOnGround(true);
        return p;
    }

    public static Block block(String id) {
        Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        if (b == null || (b == Blocks.AIR && !id.equals("minecraft:air"))) throw new IllegalStateException("no block " + id);
        return b;
    }

    public static IMaterial material(String id) {
        IMaterial m = MaterialRegistry.getMaterial(new MaterialId(id));
        if (m == IMaterial.UNKNOWN) throw new IllegalStateException("no material " + id);
        return m;
    }

    public static ItemStack item(String id) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(id)));
    }

    public static ItemStack tool(String toolId, String... mats) {
        var item = (IModifiable) ForgeRegistries.ITEMS.getValue(new ResourceLocation(toolId));
        IMaterial[] m = new IMaterial[mats.length];
        for (int i = 0; i < mats.length; i++) m[i] = material(mats[i]);
        return ToolBuildHandler.buildItemFromMaterials(item, MaterialNBT.of(m));
    }

    public static ItemStack pick(int step) {
        String head = STEPS[step - 1][1];
        return head == null ? item("btcf:steel_pickaxe") : tool("tconstruct:pickaxe", head, "tconstruct:wood", "tconstruct:wood");
    }

    public static ItemStack sledge(String head, String plates) {
        return tool("tconstruct:sledge_hammer", head, "tconstruct:wood", plates, plates);
    }

    public static ItemStack vein(String head, String plates) {
        return tool("tconstruct:vein_hammer", head, "tconstruct:wood", "tconstruct:wood", plates);
    }

    /** Breaks one block the way a player does (all events and Tinkers hooks) and returns what fell out. */
    public static List<ItemStack> mine(GameTestHelper h, ServerPlayer p, ItemStack tool, BlockPos rel, Block block) {
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(rel);
        level.setBlock(abs, block.defaultBlockState(), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, tool);
        p.gameMode.destroyBlock(abs);
        List<ItemStack> got = new ArrayList<>();
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(3))) {
            got.add(e.getItem().copy());
            e.discard();
        }
        level.setBlock(abs, Blocks.AIR.defaultBlockState(), 2);
        return got;
    }

    private static boolean gets(GameTestHelper h, ItemStack tool, String target) {
        // rock targets may be eaten by stoneshield, so a few tries; a tool that cannot take the block never gets anything
        for (int i = 0; i < 6; i++) {
            ServerPlayer p = player(h);
            if (!mine(h, p, tool.copy(), new BlockPos(2, 2, 2), block(target)).isEmpty()) return true;
        }
        return false;
    }

    /** One row per tool: which targets it got. Returns every cell that differs from the ladder. */
    public static List<String> grid(GameTestHelper h, String kind) {
        List<String> bad = new ArrayList<>();
        for (int step = 1; step <= 12; step++) {
            ItemStack tool;
            if (kind.equals("pickaxe")) tool = pick(step);
            else if (STEPS[step - 1][1] == null) continue;
            else tool = kind.equals("sledge") ? sledge(STEPS[step - 1][1], STEPS[step - 1][1]) : vein(STEPS[step - 1][1], STEPS[step - 1][1]);
            StringBuilder row = new StringBuilder();
            List<String> extra = new ArrayList<>(), missing = new ArrayList<>();
            for (var t : TARGETS.entrySet()) {
                boolean got = gets(h, tool, t.getKey());
                boolean want = step >= t.getValue();
                String n = t.getKey().substring(t.getKey().indexOf(':') + 1).replace("ladder_", "");
                if (got && !want) extra.add(n);
                if (!got && want) missing.add(n);
                row.append(got ? '1' : '0');
            }
            LOG.add(String.format("GRID %s %2d %-10s %s extra=%s missing=%s", kind, step, STEPS[step - 1][0], row, extra, missing));
            if (!extra.isEmpty() || !missing.isEmpty()) bad.add(kind + " " + STEPS[step - 1][0] + " extra=" + extra + " missing=" + missing);
        }
        return bad;
    }

    public static String tierName(ItemStack s) {
        if (s.getTag() != null && s.getTag().contains("tic_stats")) return s.getTag().getCompound("tic_stats").getString("tconstruct:harvest_tier");
        return "btcf:soulforged_steel";
    }

    public static float stat(ItemStack s, slimeknights.tconstruct.library.tools.stat.FloatToolStat st) {
        return ToolStack.from(s).getStats().get(st);
    }

    /** The speed the game would really mine copper ore at with this tool: every event and trait applied. */
    public static float digSpeed(GameTestHelper h, ServerPlayer p, ItemStack tool, int y) {
        p.setItemInHand(InteractionHand.MAIN_HAND, tool);
        BlockPos abs = h.absolutePos(new BlockPos(1, 1, 1));
        return p.getDigSpeed(Blocks.COPPER_ORE.defaultBlockState(), new BlockPos(abs.getX(), y, abs.getZ()));
    }

    public static ItemStack worn(ItemStack s, float fraction) {
        ItemStack c = s.copy();
        if (c.getTag() != null && c.getTag().contains("tic_stats")) {
            ToolStack t = ToolStack.from(c);
            t.setDamage((int) (t.getStats().get(ToolStats.DURABILITY) * fraction));
        } else {
            c.setDamageValue((int) (c.getMaxDamage() * fraction));
        }
        return c;
    }

    public static void stats(GameTestHelper h) {
        LOG.add("STATS step | name | tier | durability | stat speed | attack | dig y=100 | dig y=0 | dig y=-58 | dig y=-58 worn 25% | worn 75%");
        for (int step = 1; step <= 12; step++) {
            ItemStack s = pick(step);
            ServerPlayer p = player(h);
            float dur, speed, atk;
            if (STEPS[step - 1][1] != null) {
                dur = stat(s, ToolStats.DURABILITY);
                speed = stat(s, ToolStats.MINING_SPEED);
                atk = stat(s, ToolStats.ATTACK_DAMAGE);
            } else {
                dur = s.getMaxDamage();
                speed = ((net.minecraft.world.item.TieredItem) s.getItem()).getTier().getSpeed();
                atk = 1.0F + (float) s.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND)
                        .get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).stream().mapToDouble(m -> m.getAmount()).sum();
            }
            LOG.add(String.format(Locale.ROOT, "STATS %d | %s | %s | %.0f | %.2f | %.2f | %.2f | %.2f | %.2f | %.2f | %.2f",
                    step, STEPS[step - 1][0], tierName(s), dur, speed, atk,
                    digSpeed(h, p, s, 100), digSpeed(h, p, s, 0), digSpeed(h, p, s, -58),
                    digSpeed(h, p, worn(s, 0.25F), -58), digSpeed(h, p, worn(s, 0.75F), -58)));
        }
    }

    // ---- traits ----

    private static int damage(ItemStack s) {
        return ToolStack.from(s).getDamage();
    }

    private static String wear(GameTestHelper h, ItemStack start, Block block, int n) {
        ItemStack tool = start.copy();
        int drops = 0;
        for (int i = 0; i < n; i++) {
            ServerPlayer p = player(h);
            drops += mine(h, p, tool, new BlockPos(2, 2, 2), block).size();
            tool = p.getMainHandItem();
        }
        return n + " blocks: wear " + damage(tool) + ", drop stacks " + drops + ", stoneshield " + ToolStack.from(tool).getPersistentData().getInt(new ResourceLocation("tconstruct", "stoneshield"));
    }

    public static void traits(GameTestHelper h) {
        for (int step = 1; step <= 11; step++) {
            LOG.add("TRAIT list " + STEPS[step - 1][0] + ": " + ToolStack.from(pick(step)).getModifiers().getModifiers());
        }
        // deep iron: stoneshield against what BTCF really drops
        ItemStack deep = pick(5);
        ItemStack deepNo = tool("tconstruct:pickaxe", "tconstruct:steel", "tconstruct:wood", "tconstruct:wood");
        for (String b : new String[] {"minecraft:cobblestone", "minecraft:netherrack", "minecraft:gravel", "minecraft:stone", "minecraft:deepslate", "btcf:deep_strata_stone"}) {
            LOG.add("TRAIT deep iron trait, " + b + ", " + wear(h, deep, block(b), 60));
        }
        LOG.add("TRAIT control steel, minecraft:cobblestone, " + wear(h, deepNo, Blocks.COBBLESTONE, 60));
        // adamantium: the proposed reinforced against plain wear
        LOG.add("TRAIT reinforced adamantium, copper_ore, " + wear(h, pick(11), Blocks.COPPER_ORE, 100));
        LOG.add("TRAIT control netherite, copper_ore, " + wear(h, pick(10), Blocks.COPPER_ORE, 100));
        LOG.add("TRAIT wear deep iron on stone, " + wear(h, pick(5), Blocks.STONE, 100));
        LOG.add("TRAIT control iron on stone, " + wear(h, pick(4), Blocks.STONE, 100));
        // mithril: momentum after mining; ore and stone go through btcf's own break handling
        for (String b : new String[] {"minecraft:cobblestone", "minecraft:obsidian", "minecraft:copper_ore", "minecraft:iron_ore", "minecraft:stone", "minecraft:deepslate", "btcf:deep_strata_stone"}) {
            ServerPlayer p = player(h);
            ItemStack m = pick(8);
            float before = digSpeed(h, p, m, 0);
            for (int i = 0; i < 12; i++) {
                mine(h, p, m, new BlockPos(2, 2, 2), block(b));
                m = p.getMainHandItem();
            }
            float after = digSpeed(h, p, m, 0);
            LOG.add(String.format(Locale.ROOT, "TRAIT momentum after 12 %s: dig speed %.2f -> %.2f, effects %s", b, before, after, p.getActiveEffects()));
        }
        // iron: magnetic
        MobEffect magnet = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("tconstruct", "magnetic"));
        for (String b : new String[] {"minecraft:cobblestone", "minecraft:copper_ore", "minecraft:iron_ore", "minecraft:stone"}) {
            ServerPlayer p = player(h);
            mine(h, p, pick(4), new BlockPos(2, 2, 2), block(b));
            var eff = p.getEffect(magnet);
            String moved = "no magnet effect";
            if (eff != null) {
                Vec3 at = p.position().add(2.5, 0.2, 0);
                ItemEntity e = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(Items.DIAMOND));
                e.setDeltaMovement(Vec3.ZERO);
                h.getLevel().addFreshEntity(e);
                magnet.applyEffectTick(p, eff.getAmplifier());
                moved = String.format(Locale.ROOT, "effect on, item 2.5 blocks away got velocity x=%.3f (negative = towards player)", e.getDeltaMovement().x);
                e.discard();
            }
            LOG.add("TRAIT magnetic after mining " + b + ": " + moved);
        }
        // speed traits on their own: same tool stat, different situation
        for (int step : new int[] {2, 3, 7}) {
            ServerPlayer p = player(h);
            ItemStack s = pick(step);
            float base = stat(s, ToolStats.MINING_SPEED);
            LOG.add(String.format(Locale.ROOT, "TRAIT speed %s: tool stat %.2f; real y=120 %.2f, y=64 %.2f, y=0 %.2f, y=-58 %.2f; at y=120 worn 10%% %.2f, 40%% %.2f, 60%% %.2f",
                    STEPS[step - 1][0], base, digSpeed(h, p, s, 120), digSpeed(h, p, s, 64), digSpeed(h, p, s, 0), digSpeed(h, p, s, -58),
                    digSpeed(h, p, worn(s, 0.1F), 120), digSpeed(h, p, worn(s, 0.4F), 120), digSpeed(h, p, worn(s, 0.6F), 120)));
        }
    }

    // ---- upgrades, hammer parts, other heads ----

    public static void upgrades(GameTestHelper h) {
        for (String mod : new String[] {"tconstruct:diamond", "tconstruct:emerald", "tconstruct:netherite"}) {
            for (int step : new int[] {2, 4, 6}) {
                ToolStack t = ToolStack.from(pick(step));
                t.addModifier(new ModifierId(mod), 1);
                ItemStack out = t.createStack();
                LOG.add(String.format(Locale.ROOT, "UPGRADE %s on %s: tier %s, speed %.2f -> %.2f", mod, STEPS[step - 1][0], tierName(out),
                        stat(pick(step), ToolStats.MINING_SPEED), stat(out, ToolStats.MINING_SPEED)));
            }
        }
    }

    public static void hammerParts(GameTestHelper h) {
        for (String[] c : new String[][] {{"tconstruct:flint", "tconstruct:manyullyn"}, {"tconstruct:manyullyn", "tconstruct:flint"}}) {
            ItemStack s = sledge(c[0], c[1]);
            ItemStack v = vein(c[0], c[1]);
            LOG.add("HAMMER head " + c[0] + " plates " + c[1] + ": sledge tier " + tierName(s) + " (obsidian " + gets(h, s, "minecraft:obsidian")
                    + "), vein tier " + tierName(v) + " (obsidian " + gets(h, v, "minecraft:obsidian") + ")");
        }
    }

    /** Break the middle of a 3x3 wall with a hammer: how many blocks go, and does anything above its level go with them? */
    public static void hammerAoe(GameTestHelper h) {
        String[][] walls = {{"minecraft:cobblestone", "minecraft:cobblestone"}, {"minecraft:copper_ore", "minecraft:copper_ore"},
                {"minecraft:copper_ore", "minecraft:iron_ore"}, {"minecraft:stone", "minecraft:stone"}, {"minecraft:iron_ore", "minecraft:iron_ore"},
                {"minecraft:deepslate", "minecraft:deepslate"}, {"minecraft:cobblestone", "btcf:ladder_manganese_ore"}, {"minecraft:obsidian", "minecraft:obsidian"}};
        for (String kind : new String[] {"sledge", "vein"}) {
            for (int step : new int[] {2, 4, 6}) {
                for (String[] w : walls) {
                    var level = h.getLevel();
                    ServerPlayer p = player(h);
                    p.setPos(h.absoluteVec(new Vec3(2.5, 1.5, 0.5)));
                    p.setYRot(0);
                    p.setXRot(0);
                    for (int x = 1; x <= 3; x++) for (int y = 2; y <= 4; y++) {
                        level.setBlock(h.absolutePos(new BlockPos(x, y, 3)), block((x + y) % 2 == 1 ? w[0] : w[1]).defaultBlockState(), 2);
                    }
                    String head = STEPS[step - 1][1];
                    p.setItemInHand(InteractionHand.MAIN_HAND, kind.equals("sledge") ? sledge(head, head) : vein(head, head));
                    net.minecraftforge.common.ForgeHooks.onLeftClickBlock(p, h.absolutePos(new BlockPos(2, 3, 3)), net.minecraft.core.Direction.NORTH,
                            net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK);
                    p.gameMode.destroyBlock(h.absolutePos(new BlockPos(2, 3, 3)));
                    Map<String, Integer> left = new LinkedHashMap<>();
                    for (int x = 1; x <= 3; x++) for (int y = 2; y <= 4; y++) {
                        BlockState now = level.getBlockState(h.absolutePos(new BlockPos(x, y, 3)));
                        left.merge(ForgeRegistries.BLOCKS.getKey(now.getBlock()).getPath(), 1, Integer::sum);
                        level.setBlock(h.absolutePos(new BlockPos(x, y, 3)), Blocks.AIR.defaultBlockState(), 2);
                    }
                    Map<String, Integer> got = new LinkedHashMap<>();
                    for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(2, 3, 3))).inflate(5))) {
                        got.merge(ForgeRegistries.ITEMS.getKey(e.getItem().getItem()).getPath(), e.getItem().getCount(), Integer::sum);
                        e.discard();
                    }
                    LOG.add("AOE " + kind + " " + STEPS[step - 1][0] + " wall " + w[0].split(":")[1] + "/" + w[1].split(":")[1] + " (middle " + w[0].split(":")[1] + "): left " + left + " dropped " + got);
                }
            }
        }
    }

    public static void drops(GameTestHelper h) {
        for (int step = 1; step <= 12; step++) {
            for (String b : new String[] {"minecraft:stone", "minecraft:deepslate", "btcf:deep_strata_stone", "minecraft:iron_ore"}) {
                ServerPlayer p = player(h);
                List<String> got = new ArrayList<>();
                for (ItemStack s : mine(h, p, pick(step), new BlockPos(2, 2, 2), block(b))) got.add(s.getCount() + " " + ForgeRegistries.ITEMS.getKey(s.getItem()).getPath());
                LOG.add("DROPS " + STEPS[step - 1][0] + " " + b + ": " + got);
            }
        }
    }

    public static void lavaDrop(GameTestHelper h, int step) {
        Vec3 at = h.absoluteVec(new Vec3(step == 4 ? 0.5 : step == 10 ? 2.5 : 4.5, 2, 0.5));
        ItemEntity e = new ItemEntity(h.getLevel(), at.x, at.y, at.z, pick(step));
        e.setDeltaMovement(Vec3.ZERO);
        e.setNoGravity(true);
        h.getLevel().addFreshEntity(e);
    }

    public static List<String> lavaResult(GameTestHelper h) {
        List<String> bad = new ArrayList<>();
        var all = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absoluteVec(new Vec3(2.5, 2, 0.5)), h.absoluteVec(new Vec3(2.5, 2, 0.5))).inflate(4));
        for (ItemEntity i : all) {
            i.hurt(h.getLevel().damageSources().lava(), 100);
            LOG.add("CLAIM lava " + tierName(i.getItem()) + " pick dropped: " + i.getClass().getSimpleName() + " fireImmune=" + i.fireImmune() + " destroyedByLava=" + i.isRemoved());
            i.discard();
        }
        if (all.size() != 3) bad.add("expected 3 dropped picks, found " + all.size());
        return bad;
    }

    /** Netherite's "does not burn in lava", the damage claim of manyullyn and what upgrades do to the top picks. */
    public static void claims(GameTestHelper h) {
        var level = h.getLevel();
        for (int step = 1; step <= 12; step++) {
            StringBuilder out = new StringBuilder();
            for (float[] hp : new float[][] {{0.5F, 0.5F}, {1.0F, 0.5F}, {1.0F, 1.0F}}) {
                ServerPlayer p = player(h);
                ItemStack s = pick(step);
                p.setItemInHand(InteractionHand.MAIN_HAND, s);
                p.getAttributes().addTransientAttributeModifiers(s.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND));
                var z = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(level);
                z.setPos(h.absoluteVec(new Vec3(2.5, 2, 1.5)));
                level.addFreshEntity(z);
                z.setHealth(z.getMaxHealth() * hp[1]);
                for (int i = 0; i < 40; i++) p.doTick();
                p.setHealth(p.getMaxHealth() * hp[0]);
                float before = z.getHealth();
                p.attack(z);
                out.append(String.format(Locale.ROOT, " you %.0f%% target %.0f%%: %.2f;", hp[0] * 100, hp[1] * 100, before - z.getHealth()));
                z.discard();
            }
            LOG.add("CLAIM hit " + STEPS[step - 1][0] + " pick:" + out);
        }
        // swapping the head in the Tinker station keeps the upgrades, so speed upgrades travel up the ladder
        ToolStack swap = ToolStack.from(pick(4));
        swap.addModifier(new ModifierId("tconstruct:haste"), 2);
        swap.replaceMaterial(0, new MaterialId("btcf:ladder_deep_iron"));
        LOG.add("CLAIM head swap iron to deep iron: tier " + tierName(swap.createStack()) + ", modifiers " + swap.getModifiers().getModifiers());
        for (String[] c : new String[][] {{"4", "tconstruct:haste", "3"}, {"11", "tconstruct:haste", "3"}, {"4", "tconstruct:diamond", "1"}, {"6", "tconstruct:diamond", "1"}}) {
            ToolStack t = ToolStack.from(pick(Integer.parseInt(c[0])));
            t.addModifier(new ModifierId(c[1]), Integer.parseInt(c[2]));
            ItemStack out = t.createStack();
            ServerPlayer p = player(h);
            LOG.add(String.format(Locale.ROOT, "CLAIM upgrade %s %s on %s: speed %.2f, real dig %.2f, durability %.0f, tier %s", c[1], c[2], STEPS[Integer.parseInt(c[0]) - 1][0],
                    stat(out, ToolStats.MINING_SPEED), digSpeed(h, p, out, 100), stat(out, ToolStats.DURABILITY), tierName(out)));
        }
        ItemStack eff = pick(12);
        eff.enchant(net.minecraft.world.item.enchantment.Enchantments.BLOCK_EFFICIENCY, 5);
        ServerPlayer p = player(h);
        p.getAttributes().addTransientAttributeModifiers(eff.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND));
        LOG.add(String.format(Locale.ROOT, "CLAIM soulforged with Efficiency V: real dig %.2f", digSpeed(h, p, eff, 100)));
    }

    /** Every head material Tinkers loaded, with the mining level it really has now. */
    public static void allHeads() {
        var order = TierSortingRegistry.getSortedTiers();
        StringBuilder o = new StringBuilder("TIERS order:");
        for (Tier t : order) o.append(' ').append(TierSortingRegistry.getName(t));
        LOG.add(o.toString());
        for (IMaterial m : MaterialRegistry.getMaterials()) {
            var head = MaterialRegistry.getInstance().<HeadMaterialStats>getMaterialStats(m.getIdentifier(), HeadMaterialStats.ID);
            head.ifPresent(s -> LOG.add(String.format(Locale.ROOT, "HEAD %s: tier %s, dur %d, speed %.2f, attack %.2f, craftable %s, hidden %s",
                    m.getIdentifier(), TierSortingRegistry.getName(s.tier()), s.durability(), s.miningSpeed(), s.attack(), m.isCraftable(), m.isHidden())));
        }
    }

    /** The new metals: material loads, the pick head part takes it, a pickaxe and both hammers build, and is there a fluid to cast it from? */
    public static List<String> newHeads() {
        List<String> bad = new ArrayList<>();
        for (String id : new String[] {"btcf:ladder_deep_iron", "btcf:ladder_mithril", "btcf:ladder_netherite", "btcf:ladder_adamantium"}) {
            MaterialId mid = new MaterialId(id);
            if (MaterialRegistry.getMaterial(mid) == IMaterial.UNKNOWN) {
                bad.add(id + " not loaded");
                continue;
            }
            var part = (IToolPart) ForgeRegistries.ITEMS.getValue(new ResourceLocation("tconstruct", "pick_head"));
            if (!part.canUseMaterial(mid)) bad.add(id + " refused by the pick head");
            ItemStack p = tool("tconstruct:pickaxe", id, "tconstruct:wood", "tconstruct:wood");
            if (stat(p, ToolStats.DURABILITY) <= 1) bad.add(id + " pickaxe has no durability");
            sledge(id, id);
            vein(id, id);
            var fluids = MaterialCastingLookup.getCastingFluids(slimeknights.tconstruct.library.materials.definition.MaterialVariantId.create(mid, ""));
            LOG.add("NEWHEAD " + id + ": pickaxe tier " + tierName(p) + ", casting fluid recipes " + fluids.size());
        }
        return bad;
    }
}
