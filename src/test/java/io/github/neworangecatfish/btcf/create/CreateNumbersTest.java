package io.github.neworangecatfish.btcf.create;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Pure rules of the Create side: the dynamo numbers, the machine threshold, and the rule that only create.* touches Create. */
class CreateNumbersTest {
    private static final Path ROOT = Path.of("").toAbsolutePath();

    @Test
    void oneWaterWheelRunsTwoBasicMekanismMachinesAtDefaultEfficiency() {
        // 64 RPM x 4 = 256 SU, about one Create water wheel
        assertEquals(256.0, CreateNumbers.dynamoSu(64), 1e-9);
        double fe = CreateNumbers.dynamoFePerTick(64, CreateNumbers.EFFICIENCY_DEFAULT);
        assertEquals(51.2, fe, 1e-9);
        assertTrue(fe >= 51.0 && fe < 52.0, "two basic Mekanism machines run on about 51 FE a tick, got " + fe);
    }

    @Test
    void waterWheelCapBreaksTheWheelAfterTheLimit() {
        assertEquals(10, CreateNumbers.WATER_WHEELS_DEFAULT);
        assertFalse(CreateNumbers.waterWheelsOverLimit(10, 10), "the tenth wheel is fine");
        assertTrue(CreateNumbers.waterWheelsOverLimit(11, 10), "the eleventh breaks");
        assertEquals(1, CreateNumbers.clampWheelCap(-5));
        assertEquals(100, CreateNumbers.clampWheelCap(5000));
        assertEquals(7, CreateNumbers.clampWheelCap(7));
    }

    @Test
    void dynamosOnOneNetworkFollowAFallingCurve() {
        assertEquals(1.0, CreateNumbers.dynamoNetworkShare(0), 1e-12);
        assertEquals(1.0, CreateNumbers.dynamoNetworkShare(1), 1e-12);
        assertEquals(1.75 / 2, CreateNumbers.dynamoNetworkShare(2), 1e-12);
        double previousTotal = 1.0;
        for (int n = 2; n <= 60; n++) {
            double total = CreateNumbers.dynamoNetworkShare(n) * n;
            assertTrue(total > previousTotal, "more dynamos still give a little more at " + n);
            assertTrue(total < 4.0, "a network never passes 4 dynamos' worth, got " + total + " at " + n);
            previousTotal = total;
        }
        assertEquals(2.734375, CreateNumbers.dynamoNetworkShare(4) * 4, 1e-9);
        assertTrue(CreateNumbers.dynamoNetworkShare(10) * 10 < 4.0);
    }

    @Test
    void reverseRotationGeneratesTheSame() {
        assertEquals(CreateNumbers.dynamoFePerTick(64, 20), CreateNumbers.dynamoFePerTick(-64, 20), 1e-12);
        assertEquals(0.0, CreateNumbers.dynamoFePerTick(0, 20), 0.0);
    }

    @Test
    void efficiencyIsClampedToFiveToFifty() {
        assertEquals(5, CreateNumbers.clampEfficiency(-3));
        assertEquals(5, CreateNumbers.clampEfficiency(1));
        assertEquals(20, CreateNumbers.clampEfficiency(20));
        assertEquals(50, CreateNumbers.clampEfficiency(99));
        assertEquals(CreateNumbers.dynamoFePerTick(64, 5), CreateNumbers.dynamoFePerTick(64, 0), 1e-12);
        assertEquals(CreateNumbers.dynamoFePerTick(64, 50), CreateNumbers.dynamoFePerTick(64, 500), 1e-12);
        assertTrue(CreateNumbers.dynamoFePerTick(64, 50) > CreateNumbers.dynamoFePerTick(64, 5));
    }

    @Test
    void fractionalRateAddsUpToTheRightEnergy() {
        // the block entity carries the fraction: 1000 ticks at 20.48 FE must give 20480 FE (within one FE)
        double carry = 0;
        long total = 0;
        for (int i = 0; i < 1000; i++) {
            carry += CreateNumbers.dynamoFePerTick(64, 20);
            int whole = (int) carry;
            carry -= whole;
            total += whole;
        }
        assertTrue(Math.abs(total - 20480) <= 1, "total " + total);
    }

    @Test
    void machinesRunFromFourRpmInEitherDirection() {
        assertFalse(CreateNumbers.machineRuns(0));
        assertFalse(CreateNumbers.machineRuns(3.9F));
        assertTrue(CreateNumbers.machineRuns(4));
        assertTrue(CreateNumbers.machineRuns(-16));
    }

    @Test
    void stoneCrankCanRunALoadButAndesiteIsStronger() {
        double stone = CreateNumbers.STONE_CRANK_CAPACITY * CreateNumbers.STONE_CRANK_RPM;
        double andesite = CreateNumbers.ANDESITE_CRANK_CAPACITY * CreateNumbers.ANDESITE_CRANK_RPM;
        assertEquals(64.0, stone, 1e-9);
        assertEquals(256.0, andesite, 1e-9);
        // a stone crank turns a hopper plus a turntable, not a pulley as well
        double load = CreateNumbers.HOPPER_IMPACT + CreateNumbers.TURNTABLE_IMPACT;
        assertTrue(load <= CreateNumbers.STONE_CRANK_CAPACITY);
        assertTrue(load + CreateNumbers.PULLEY_IMPACT > CreateNumbers.STONE_CRANK_CAPACITY);
        assertTrue(CreateNumbers.machineRuns(CreateNumbers.STONE_CRANK_RPM));
    }

    /** btcf must start without Create: only create.* may import it (the JVM then never loads those classes without Create). */
    @Test
    void aStoneCrankCarriesTheFirstBtwMachines() {
        double crank = CreateNumbers.STONE_CRANK_CAPACITY * CreateNumbers.STONE_CRANK_RPM;
        assertTrue(CreateNumbers.MILLSTONE_IMPACT * CreateNumbers.STONE_CRANK_RPM <= crank, "one mill stone");
        assertTrue(2 * CreateNumbers.BELLOWS_IMPACT * CreateNumbers.STONE_CRANK_RPM <= crank, "two bellows");
        assertTrue((CreateNumbers.MILLSTONE_IMPACT + CreateNumbers.BELLOWS_IMPACT) * CreateNumbers.STONE_CRANK_RPM > crank,
                "not both: the limit is real from the start");
    }

    @Test
    void onlyTheCreatePackageImportsCreate() throws IOException {
        Path src = ROOT.resolve("src/main/java");
        List<String> bad;
        try (Stream<Path> s = Files.walk(src)) {
            bad = s.filter(p -> p.toString().endsWith(".java") && !p.toString().replace('\\', '/').contains("/btcf/create/")).filter(p -> {
                try {
                    String text = Files.readString(p);
                    return text.contains("com.simibubi") || text.contains("dev.engine_room") || text.contains("net.createmod");
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            }).map(p -> src.relativize(p).toString()).collect(Collectors.toList());
        }
        assertTrue(bad.isEmpty(), "files outside create/ that name Create classes: " + bad);
    }

    /** The files that name Create types must not be used from outside create/ except through CreateMachines and CreateBootstrap. */
    @Test
    void outsideCodeReachesCreateOnlyThroughTheTwoEntryClasses() throws IOException {
        Path src = ROOT.resolve("src/main/java");
        List<String> bad;
        try (Stream<Path> s = Files.walk(src)) {
            bad = s.filter(p -> p.toString().endsWith(".java") && !p.toString().replace('\\', '/').contains("/btcf/create/")).filter(p -> {
                try {
                    return Files.readString(p).replaceAll("create\\.kinetic\\.(CreateMachines|CreateBootstrap)", "").contains("create.kinetic.");
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            }).map(p -> src.relativize(p).toString()).collect(Collectors.toList());
        }
        assertTrue(bad.isEmpty(), "files that use other create.kinetic classes: " + bad);
    }
}
