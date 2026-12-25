package io.github.neworangecatfish.btcf.create.kinetic;

/** Implemented on Create's kinetic block entity by our mixin, so that the belt's mixin can set what gets saved. */
public interface StressRecord {
    void btcf$recordStress(float impact);
}
