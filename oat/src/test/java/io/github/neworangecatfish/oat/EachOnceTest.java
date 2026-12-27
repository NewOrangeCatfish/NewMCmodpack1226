package io.github.neworangecatfish.oat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import io.github.neworangecatfish.oat.startup.EachOnce;
import org.junit.jupiter.api.Test;

class EachOnceTest {
    @Test
    void sameObjectRunsOnceEqualObjectsEachRun() {
        String a = new String("pipe");
        String equalToA = new String("pipe");
        String b = new String("fence");
        List<String> ran = new ArrayList<>();
        EachOnce.run(List.of(a, b, a, equalToA, b, a), ran::add);
        assertEquals(3, ran.size());
        assertEquals(System.identityHashCode(a), System.identityHashCode(ran.get(0)));
        assertEquals(System.identityHashCode(b), System.identityHashCode(ran.get(1)));
        assertEquals(System.identityHashCode(equalToA), System.identityHashCode(ran.get(2)));
    }
}
