package io.github.neworangecatfish.btcf.extras;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * BTW TuningForkItem: the pitch is a number 0 to 24 (BTW kept it in the damage value; here it is the {@code Pitch} tag, 0 when
 * missing). Right click a block to play that note with the instrument of the block (harp, bass drum for stone, snare for sand,
 * hat for glass, bass for wood), at pitch 2^((note - 12) / 12), with a note particle. (BTW CE 3.1.1, CC BY 4.0)
 */
public class TuningForkItem extends Item {
    public static final String[] PITCH_NAMES = {"F#", "G", "G#", "A", "A#", "B", "C", "C#", "D", "D#", "E", "F",
            "F#", "G", "G#", "A", "A#", "B", "C", "C#", "D", "D#", "E", "F", "F#"};
    public static final int MAX_PITCH = 24;

    public TuningForkItem(Properties props) {
        super(props);
    }

    public static int pitch(ItemStack stack) {
        var tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(MAX_PITCH, tag.getInt("Pitch")));
    }

    public static ItemStack withPitch(ItemStack stack, int pitch) {
        stack.getOrCreateTag().putInt("Pitch", Math.max(0, Math.min(MAX_PITCH, pitch)));
        return stack;
    }

    /** Playback speed of a note: one octave up every 12 steps, 1.0 at 12. */
    public static float frequency(int note) {
        return (float) Math.pow(2.0, (note - 12) / 12.0);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        int note = pitch(ctx.getItemInHand());
        NoteBlockInstrument instrument = level.getBlockState(pos).instrument();
        if (!level.isClientSide) {
            level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, instrument.getSoundEvent().value(), SoundSource.RECORDS, 3.0F, frequency(note));
            ((ServerLevel) level).sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 0, note / 24.0, 0.0, 0.0, 1.0);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int p = pitch(stack);
        tooltip.add(Component.literal("Pitch: " + p + " - " + PITCH_NAMES[p]));
    }
}
