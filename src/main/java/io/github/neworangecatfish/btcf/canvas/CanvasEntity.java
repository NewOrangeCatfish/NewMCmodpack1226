package io.github.neworangecatfish.btcf.canvas;

import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.entity.decoration.PaintingVariant;

/**
 * BTW CanvasEntity: a wall picture of one of ten sizes (a vanilla painting underneath, so placement, survival checks, saving,
 * syncing and the renderer are vanilla). It drops the canvas item. Picked at random among the pictures that fit the wall (BTW:
 * random among those with a valid surface). (read: CanvasEntity, CanvasItem)
 */
public class CanvasEntity extends Painting {
    public CanvasEntity(EntityType<? extends Painting> type, Level level) {
        super(type, level);
    }

    /** Finds a picture that fits at {@code pos} (the cell in front of the wall) facing {@code dir}. */
    public static Optional<CanvasEntity> createCanvas(Level level, BlockPos pos, Direction dir) {
        List<CanvasEntity> fitting = new ArrayList<>();
        for (RegistryObject<PaintingVariant> v : CanvasRegistry.PICTURES) {
            CanvasEntity c = new CanvasEntity(CanvasRegistry.CANVAS.get(), level);
            c.pos = pos;
            c.setVariant(v.getHolder().orElseThrow());
            c.setDirection(dir);
            if (c.survives()) fitting.add(c);
        }
        if (fitting.isEmpty()) return Optional.empty();
        return Optional.of(fitting.get(level.random.nextInt(fitting.size())));
    }

    @Override
    public void dropItem(Entity brokenBy) {
        if (!level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) return;
        playSound(SoundEvents.PAINTING_BREAK, 1.0F, 1.0F);
        if (brokenBy instanceof Player p && p.getAbilities().instabuild) return;
        spawnAtLocation(new ItemStack(BtcfItems.get("canvas")));
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(BtcfItems.get("canvas"));
    }
}
