package io.github.neworangecatfish.btcf.locator;

/**
 * The flight of a pile of dust or sand that points towards a structure (BTW LocatorPileEntity and SoulSandEntity,
 * read). It starts at rest at the player's head, is pulled slowly towards a target point near itself and fades after
 * a while. The target is only a short step in the direction of the structure, so the player follows the drift.
 * Pure arithmetic of the server side of the BTW entity, so a unit test can check it.
 */
public final class PileFlight {
    public double x, y, z, vx, vy, vz;
    public final double tx, ty, tz;
    public final int maxTimer;
    /** Locator piles closer than 250 blocks use a bigger step and set this (BTW tints some particles purple). */
    public final boolean absolute;
    public int timer;

    private PileFlight(double x, double y, double z, double tx, double ty, double tz, int maxTimer, boolean absolute) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.tx = tx;
        this.ty = ty;
        this.tz = tz;
        this.maxTimer = maxTimer;
        this.absolute = absolute;
    }

    /** Emerald and diamond pile (BTW LocatorPileEntity.moveTowards). */
    public static PileFlight locator(double x, double y, double z, double structureX, double structureZ) {
        double dx = structureX - x;
        double dz = structureZ - z;
        double scaled = Math.sqrt(dx * dx + dz * dz) / 250.0;
        int max = (int) (200.0 + scaled * 10.0);
        if (scaled < 1.0) {
            return new PileFlight(x, y, z, x + dx / 50.0, y + 0.1, z + dz / 50.0, max + 100, true);
        }
        return new PileFlight(x, y, z, x + dx / 250.0, y + 0.1, z + dz / 250.0, max, false);
    }

    /** Pile of soul sand (BTW SoulSandEntity.moveTowards, lifetime 80). */
    public static PileFlight soulSand(double x, double y, double z, double structureX, double structureZ) {
        double dx = structureX - x;
        double dz = structureZ - z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist > 3.0) {
            return new PileFlight(x, y, z, x + dx / dist * 6.0, y + 0.1, z + dz / dist * 6.0, 80, false);
        }
        return new PileFlight(x, y, z, structureX, y + 0.1, structureZ, 80, false);
    }

    /** One server tick. Returns true when the flight is over. */
    public boolean tick() {
        x += vx;
        y += vy;
        z += vz;
        double speed = Math.sqrt(vx * vx + vz * vz);
        double dx = tx - x;
        double dz = tz - z;
        float dist = (float) Math.sqrt(dx * dx + dz * dz);
        float angle = (float) Math.atan2(dz, dx);
        double next = speed + (dist - speed) * 6.0E-4;
        if (dist < 1.0F) {
            next *= 0.8;
            vy *= 0.8;
        }
        vx = Math.cos(angle) * next * 0.97;
        vz = Math.sin(angle) * next * 0.97;
        vy += ((y < ty ? 1.0 : -1.0) - vy) * 0.015F;
        timer++;
        return timer > maxTimer;
    }
}
