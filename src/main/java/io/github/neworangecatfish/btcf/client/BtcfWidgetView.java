package io.github.neworangecatfish.btcf.client;

import net.minecraft.advancements.Advancement;

/** What the advancement screen mixins need from a vanilla {@code AdvancementWidget} (implemented by {@code AdvancementWidgetMixin}). */
public interface BtcfWidgetView {
    Advancement btcf$advancement();

    /** Vanilla hides secret nodes until they are done: neither drawn nor clickable. */
    boolean btcf$visible();

    int btcf$x();

    int btcf$y();
}
