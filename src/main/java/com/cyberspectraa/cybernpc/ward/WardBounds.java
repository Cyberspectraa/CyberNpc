package com.cyberspectraa.cybernpc.ward;

/** Immutable footprint. The high limits are the outside faces of the last blocks. */
public record WardBounds(int west, int north, int east, int south) {
    public static WardBounds between(int ax, int az, int bx, int bz) {
        return new WardBounds(Math.min(ax, bx), Math.min(az, bz),
                Math.max(ax, bx) + 1, Math.max(az, bz) + 1);
    }

    public boolean contains(double x, double z) {
        return x >= west && x < east && z >= north && z < south;
    }

    /** Aim just inside the closest edge, including one-column wards. */
    public int returnX(int x) { return inset(x, west, east); }
    public int returnZ(int z) { return inset(z, north, south); }

    private static int inset(int n, int lo, int hi) {
        int margin = Math.min(2, (hi - lo - 1) / 2);
        return Math.max(lo + margin, Math.min(hi - 1 - margin, n));
    }

    public boolean overlaps(double x, double z, double radius) {
        return x + radius > west && x - radius < east
                && z + radius > north && z - radius < south;
    }

    /** Swept horizontal footprint, including fast mobs crossing a narrow strip in a tick. */
    public boolean crosses(double x, double z, double toX, double toZ, double r) {
        if (Math.max(x, toX) + r <= west || Math.min(x, toX) - r >= east
                || Math.max(z, toZ) + r <= north || Math.min(z, toZ) - r >= south) return false;
        double dx = toX - x, dz = toZ - z;
        if (dx == 0 || dz == 0) return true;
        double t0 = (west - r - x) / dx, t1 = (east + r - x) / dx;
        double u0 = (north - r - z) / dz, u1 = (south + r - z) / dz;
        return Math.max(Math.min(t0, t1), Math.min(u0, u1))
                < Math.min(Math.max(t0, t1), Math.max(u0, u1));
    }
}
