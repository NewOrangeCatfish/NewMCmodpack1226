package io.github.neworangecatfish.oat.hiding.check;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.oat.hiding.Boxes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Draws every mob and block entity of every installed mod into a {@link Recorder} and compares how far the drawing reaches
 * with the box the hiding tests. Anything that sticks out would disappear while part of it can still be seen.
 */
final class Zoo {
    private static final int GRID = 14;
    private static final int PER_BATCH = 16;
    private static final int Y = -60;

    /** Worst overshoot per kind, and how many times it was measured. */
    private final Map<String, Double> worst = new TreeMap<>();
    private final Map<String, String> where = new TreeMap<>();
    private final java.util.Set<String> measured = new TreeSet<>();
    private final Map<String, double[]> reach = new TreeMap<>();
    private final java.util.Set<String> neverHidden = new TreeSet<>();
    private final java.util.Set<String> drewNothing = new TreeSet<>();
    private final java.util.Set<String> failed = new TreeSet<>();

    private final HidingCheck.Script script;

    Zoo(HidingCheck.Script script) {
        this.script = script;
    }

    void build() {
        script.calmWorld();
        script.command("fill -40 -61 -10 40 -61 90 minecraft:stone", "time set 18000");
        script.stand(0.5, -50, -6, 0, 30);
        script.pause(60);
        String only = System.getProperty("oat.hiding.check.only", "");
        if (only.isEmpty() || only.equals("entities")) {
            entities();
            dragons();
        }
        if (only.isEmpty() || only.equals("blocks")) {
            blockEntities();
        }
        script.then(this::summary);
    }

    private void entities() {
        List<EntityType<?>> types = new ArrayList<>();
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES) {
            if (type != EntityType.PLAYER && type != EntityType.ENDER_DRAGON && type != EntityType.WITHER
                    && !ForgeRegistries.ENTITY_TYPES.getKey(type).toString().contains("dragon")) {
                types.add(type);
            }
        }
        types.add(EntityType.WITHER);
        // standing still, on fire while holding things, young, and walking about
        for (String pass : new String[] {"still", "burning", "young", "moving", "angry"}) {
            for (int from = 0; from < types.size(); from += PER_BATCH) {
                List<EntityType<?>> batch = types.subList(from, Math.min(types.size(), from + PER_BATCH));
                script.server(server -> summon(server, batch, pass));
                script.pause(12);
                for (int i = 0; i < (pass.equals("angry") ? 5 : 3); i++) {
                    if (pass.equals("angry")) {
                        script.then(Zoo::strike);
                        script.pause(1 + i * 2);
                    }
                    script.then(() -> measureEntities(pass));
                    script.pause(7);
                }
                script.server(this::clear);
                script.pause(4);
            }
        }
    }

    private void summon(MinecraftServer server, List<EntityType<?>> batch, String pass) {
        ServerLevel level = server.overworld();
        for (int i = 0; i < batch.size(); i++) {
            EntityType<?> type = batch.get(i);
            try {
                Entity e = type.create(level);
                if (e == null) {
                    continue;
                }
                // Other mods' things that are not creatures are never hidden, and some cannot exist without their machine.
                if (!(e instanceof LivingEntity || e instanceof ItemEntity
                        || ForgeRegistries.ENTITY_TYPES.getKey(type).getNamespace().equals("minecraft"))) {
                    neverHidden.add(ForgeRegistries.ENTITY_TYPES.getKey(type).toString());
                    continue;
                }
                if (pass.equals("young")) {
                    CompoundTag tag = new CompoundTag();
                    tag.putInt("Age", -24000);
                    tag.putBoolean("IsBaby", true);
                    tag.putInt("Size", 6);
                    CompoundTag all = e.saveWithoutId(new CompoundTag());
                    all.merge(tag);
                    e.load(all);
                }
                e.moveTo((i % 4) * GRID - 21, Y, (i / 4) * GRID + 8, 45, 0);
                if (e instanceof ItemEntity item) {
                    item.setItem(new ItemStack(Items.DIAMOND_SWORD, 64));
                    item.setUnlimitedLifetime();
                }
                if (e instanceof Mob mob) {
                    mob.setPersistenceRequired();
                    mob.setNoAi(!pass.equals("moving"));
                    mob.setAggressive(pass.equals("angry"));
                    if (pass.equals("burning") || pass.equals("angry")) {
                        mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
                        mob.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                    }
                }
                e.setInvulnerable(true);
                if (pass.equals("burning")) {
                    e.setRemainingFireTicks(2000);
                }
                level.addFreshEntity(e);
            } catch (Exception ex) {
                failed.add(ForgeRegistries.ENTITY_TYPES.getKey(type) + " (summon: " + ex.getClass().getSimpleName() + ")");
            }
        }
    }

    private void clear(MinecraftServer server) {
        List<Entity> all = new ArrayList<>();
        server.overworld().getAllEntities().forEach(all::add);
        all.stream().filter(e -> !(e instanceof Player)).forEach(Entity::discard);
    }

    private void dragons() {
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES) {
            String id = ForgeRegistries.ENTITY_TYPES.getKey(type).toString();
            if (!id.startsWith("iceandfire:") || !id.endsWith("_dragon")) {
                continue;
            }
            for (int days : new int[] {5, 30, 55, 80, 130}) {
                for (String pose : new String[] {"standing", "Flying", "Sitting", "Sleeping"}) {
                    script.server(server -> {
                        ServerLevel level = server.overworld();
                        Entity e = type.create(level);
                        CompoundTag all = e.saveWithoutId(new CompoundTag());
                        all.putInt("AgeTicks", days * 24000);
                        all.putBoolean(pose, true);
                        all.putBoolean("NoAI", !pose.equals("Flying"));
                        e.load(all);
                        e.moveTo(0, pose.equals("Flying") ? Y + 20 : Y, 40, 45, 0);
                        e.setInvulnerable(true);
                        level.addFreshEntity(e);
                    });
                    script.pause(40);
                    for (int i = 0; i < 5; i++) {
                        script.then(() -> measureEntities(pose + " day " + days));
                        script.pause(9);
                    }
                    script.server(this::clear);
                    script.pause(4);
                }
            }
        }
    }

    /** The attack movements: arms, jaws and horns swung as if hitting something. */
    private static void strike() {
        for (Entity e : Minecraft.getInstance().level.entitiesForRendering()) {
            if (e instanceof LivingEntity living && !(e instanceof Player)) {
                living.handleEntityEvent((byte) 4);
                living.swing(InteractionHand.MAIN_HAND);
            }
        }
    }

    private void measureEntities(String pass) {
        Minecraft mc = Minecraft.getInstance();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Player) {
                continue;
            }
            String id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType()).toString();
            AABB box = Boxes.alwaysDrawn(e) ? null : Boxes.entity(e);
            boolean measure = !Boxes.alwaysDrawn(e) && Boxes.candidate(e) && !Boxes.isDragon(e) && !(e instanceof HangingEntity)
                    && (!(e instanceof LivingEntity living) || living.deathTime == 0 && e.getPose() == Pose.STANDING);
            if (box == null && !measure) {
                neverHidden.add(id);
                continue;
            }
            Recorder recorder = new Recorder();
            try {
                mc.getEntityRenderDispatcher().render(e, 0, 0, 0, Mth.lerp(1, e.yRotO, e.getYRot()), 1, new PoseStack(), recorder,
                        0xF000F0);
            } catch (RuntimeException ex) {
                failed.add(id + " (draw: " + ex.getCause() + ")");
                continue;
            }
            if (measure && recorder.points > 0) {
                double scale = Math.max(1, Math.max(e.getBbWidth() / e.getType().getWidth(), e.getBbHeight() / e.getType().getHeight()));
                double[] r = reach.computeIfAbsent(id, k -> new double[3]);
                r[0] = Math.max(r[0], recorder.side() / scale);
                r[1] = Math.max(r[1], recorder.below() / scale);
                r[2] = Math.max(r[2], recorder.above() / scale);
            }
            if (box != null) {
                Vec3 at = e.position();
                note(id, pass, recorder, box.move(-at.x, -at.y, -at.z));
            }
        }
    }

    private void note(String id, String pass, Recorder recorder, AABB box) {
        if (recorder.points == 0) {
            drewNothing.add(id);
            return;
        }
        measured.add(id);
        double out = recorder.outside(box);
        if (out > worst.getOrDefault(id, Double.NEGATIVE_INFINITY)) {
            worst.put(id, out);
            where.put(id, pass + ": drawn " + recorder.reach() + ", box x " + round(box.minX) + ".." + round(box.maxX) + " y "
                    + round(box.minY) + ".." + round(box.maxY) + " z " + round(box.minZ) + ".." + round(box.maxZ));
        }
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }

    private void blockEntities() {
        List<BlockState> states = new ArrayList<>();
        for (Block block : ForgeRegistries.BLOCKS) {
            if (block instanceof EntityBlock && block != Blocks.AIR) {
                BlockState base = block.defaultBlockState();
                java.util.Set<BlockState> turned = new java.util.LinkedHashSet<>();
                for (Rotation r : Rotation.values()) {
                    turned.add(base.rotate(r));
                }
                states.addAll(turned);
            }
        }
        script.note("block entity states " + states.size());
        int perBatch = 160;
        for (int from = 0; from < states.size(); from += perBatch) {
            List<BlockState> batch = states.subList(from, Math.min(states.size(), from + perBatch));
            script.server(server -> place(server, batch));
            script.pause(14);
            for (int i = 0; i < 2; i++) {
                script.then(() -> measureBlocks(batch.size()));
                script.pause(9);
            }
            script.server(server -> {
                for (int i = 0; i < batch.size(); i++) {
                    server.overworld().setBlock(at(i), Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
                }
                clear(server);
            });
            script.pause(3);
        }
    }

    private static BlockPos at(int i) {
        return new BlockPos((i % 16) * 4 - 30, Y + 1, (i / 16) * 4 + 6);
    }

    private void place(MinecraftServer server, List<BlockState> batch) {
        for (int i = 0; i < batch.size(); i++) {
            try {
                // no neighbour updates, so that nothing pops off for lack of support
                server.overworld().setBlock(at(i), batch.get(i), 2 | 16);
                // Some cannot be saved or sent without the item that normally places them; that would stop the game.
                BlockEntity be = server.overworld().getBlockEntity(at(i));
                if (be != null) {
                    try {
                        be.getUpdateTag();
                        be.saveWithFullMetadata();
                    } catch (RuntimeException ex) {
                        server.overworld().removeBlockEntity(at(i));
                        server.overworld().setBlock(at(i), Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
                        failed.add(batch.get(i).getBlock() + " (cannot be placed bare)");
                    }
                }
            } catch (RuntimeException ex) {
                failed.add(batch.get(i).getBlock() + " (place: " + ex.getClass().getSimpleName() + ")");
            }
        }
    }

    private void measureBlocks(int count) {
        for (int i = 0; i < count; i++) {
            BlockEntity be = Minecraft.getInstance().level.getBlockEntity(at(i));
            if (be != null) {
                measureBlock(be);
            }
        }
    }

    <T extends BlockEntity> void measureBlock(T be) {
        Minecraft mc = Minecraft.getInstance();
        BlockEntityRenderer<T> renderer = mc.getBlockEntityRenderDispatcher().getRenderer(be);
        // Unformed multiblocks and the like are not drawn by the game either.
        if (renderer == null || !renderer.shouldRender(be, mc.gameRenderer.getMainCamera().getPosition())) {
            return;
        }
        String id = ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(be.getType()) + " ["
                + ForgeRegistries.BLOCKS.getKey(be.getBlockState().getBlock()) + "]";
        AABB box = Boxes.blockEntity(be);
        if (box == null) {
            neverHidden.add(id);
            return;
        }
        Recorder recorder = new Recorder();
        try {
            renderer.render(be, 1, new PoseStack(), recorder, 0xF000F0, OverlayTexture.NO_OVERLAY);
        } catch (RuntimeException ex) {
            failed.add(id + " (draw: " + ex.getClass().getSimpleName() + ")");
            return;
        }
        BlockPos p = be.getBlockPos();
        note(id, "block", recorder, box.move(-p.getX(), -p.getY(), -p.getZ()));
    }

    void summary() {
        reach.forEach((id, r) -> script.note(String.format(java.util.Locale.ROOT, "REACH %s %.2f %.2f %.2f", id, r[0], r[1], r[2])));
        int sticking = 0;
        for (Map.Entry<String, Double> e : worst.entrySet()) {
            if (e.getValue() > 0.001) {
                sticking++;
                script.note("STICKS OUT " + e.getKey() + " by " + round(e.getValue()) + " (" + where.get(e.getKey()) + ")");
            }
        }
        script.note("kinds measured " + measured.size() + ", sticking out of their box " + sticking);
        worst.entrySet().stream().sorted((a, b) -> Double.compare(b.getValue(), a.getValue())).limit(12)
                .forEach(e -> script.note("closest to the edge: " + e.getKey() + " " + round(e.getValue())));
        script.note("never hidden (" + neverHidden.size() + "): " + neverHidden);
        script.note("drew nothing through the recorder (" + drewNothing.size() + "): " + drewNothing);
        script.note("failed (" + failed.size() + "): " + failed);
    }
}
