package io.github.neworangecatfish.btcf.core.nightmare;

/** The world stage as this client last heard it (set by the HUD packet), for rules the client also has to work out. */
public final class ClientStage {
    private ClientStage() {}

    public static volatile int stage;
}
