package io.github.neworangecatfish.btcf.core.status;

/** One level of one ladder (for example hunger level 3, "famished"). */
public record StatusEffectDef(StatusCategory category, int level, String name, String langKey,
                              float multiplier, boolean multiplicative,
                              boolean movement, boolean mining, boolean attack,
                              boolean noSprint, boolean noJump, String potion) {
}
