package io.github.neworangecatfish.btcf.create;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class DynamoWorldCapTest {
    @AfterEach
    void reset() {
        DynamoWorldCap.clear();
    }

    @Test
    void dynamosOnSeparateNetworksShareOneCurve() {
        // 12 dynamos, each as if on its own network: the world still gets less than 4 dynamos' worth
        List<Object> dynamos = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            Object d = new Object();
            dynamos.add(d);
            DynamoWorldCap.update(d, true);
        }
        assertEquals(12, DynamoWorldCap.count());
        double total = DynamoWorldCap.share() * DynamoWorldCap.count();
        assertTrue(total < 4.0, "got " + total);
        assertEquals(CreateNumbers.dynamoNetworkShare(12) * 12, total, 1e-9);
    }

    @Test
    void onlyRunningDynamosCountAndRemovedOnesLeave() {
        Object a = new Object();
        Object b = new Object();
        DynamoWorldCap.update(a, true);
        assertEquals(1.0, DynamoWorldCap.share(), 1e-12);
        DynamoWorldCap.update(b, true);
        assertTrue(DynamoWorldCap.share() < 1.0);
        DynamoWorldCap.update(b, false);
        assertEquals(1, DynamoWorldCap.count());
        DynamoWorldCap.update(b, true);
        DynamoWorldCap.remove(b);
        assertEquals(1, DynamoWorldCap.count());
        assertEquals(1.0, DynamoWorldCap.share(), 1e-12);
    }
}
