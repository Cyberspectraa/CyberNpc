package com.cyberspectraa.cybernpc.ward;

/** Standalone, no Forge or test framework needed. */
public final class WardBoundsTest {
    private static void check(boolean pass) {
        if (!pass) throw new AssertionError();
    }

    public static void main(String[] args) {
        WardBounds w = WardBounds.between(4, -8, -12, 5);
        check(w.equals(WardBounds.between(-12, 5, 4, -8)));
        check(w.equals(WardBounds.between(-12, -8, 4, 5)));
        for (int x = -16; x <= 9; x++) {
            for (int z = -11; z <= 12; z++) {
                boolean inside = x >= -12 && x <= 4 && z >= -8 && z <= 5;
                check(w.contains(x, z) == inside);
                check(w.contains(x + 0.9999, z + 0.9999) == inside);
            }
        }
        check(!w.overlaps(5.5, 0, 0.5));
        check(w.overlaps(5.49, 0, 0.5));
        check(!w.crosses(5.5, 0, 5.5, 10, 0.5));
        check(!w.crosses(-15, 4, -11, 10, 0.1));
        check(w.crosses(5.5, 0, 4.9, 0, 0.5));
        check(w.crosses(-20, -16, 12, 13, 0.3));
        check(w.crosses(0, 15, 0, -16, 0.3));
        check(w.crosses(-13, 2, 6, 2, 0.35));
        check(!w.crosses(6, 7, 20, 15, 0.3));
        WardBounds strip = WardBounds.between(-2, -9, -2, -1);
        check(strip.contains(-1.001, -0.001) && !strip.contains(-1, 0));
        check(strip.crosses(-4, -6, 1, -6, 0.3));
        check(strip.returnX(-100) == -2 && strip.returnX(100) == -2);
        check(w.returnX(-18) == -10 && w.returnX(10) == 2);
        check(w.returnZ(-15) == -6 && w.returnZ(15) == 3);
        for (int size = 1; size <= 128; size++) {
            WardBounds area = WardBounds.between(-50, 30, size - 51, 31 - size);
            for (int i = -180; i <= 180; i++) {
                int x = area.returnX(i), z = area.returnZ(-i);
                check(area.contains(x, z));
                check(area.returnX(x) == x && area.returnZ(z) == z);
            }
        }
        System.out.println("WardBounds checks passed.");
    }
}
