package io.github.neworangecatfish.btcf.fishing;

/** Implemented by the fishing hook mixin so tests and code can see whether a fish is biting. */
public interface NibbleAccess {
    int btcf$nibble();
}
