package com.cyberspectraa.cybernpc.client;

import net.minecraft.client.gui.GuiGraphics;

/**
 * A screen-space, pixel-art trip through the Rift. No shader, framebuffer,
 * world camera changes, particles spawned on the server, or resource packs.
 * Fixed work per frame and continuous, deterministic motion at any GUI scale.
 */
final class RiftPassageEffect {
    private static final int RINGS = 10;
    private static final int POINTS = 36;
    private static final int MOTES = 40;
    private static final double TAU = Math.PI * 2.0;
    private static final int[] COLOURS = {
            0x42217B, 0x7131A7, 0xA64ADB, 0xD979ED, 0x59CFE9, 0x7966D8
    };

    private RiftPassageEffect() {}

    static void draw(GuiGraphics g, int w, int h, float time, float strength, float white) {
        if (w <= 0 || h <= 0) return;
        double t = time + 76.0;
        double base = Math.min(w, h);
        double cx = w * 0.5 + Math.sin(t * 0.027) * base * 0.045;
        double cy = h * 0.5 + Math.cos(t * 0.021) * base * 0.035;
        float intensity = clamp(strength);

        // A muted violet field under the pixel edges, then far-to-near
        // expanding cross sections of the fractured, twisting tunnel.
        g.fill(0, 0, w, h, argb(0x180D31, intensity * 0.68F));
        double cycle = fract(t * 0.037);
        for (int ring = RINGS - 1; ring >= 0; ring--) {
            double depth = (ring + 1.0 - cycle) / RINGS;
            double radius = base * 0.087 / (0.10 + depth);
            double twist = t * 0.012 + depth * 1.8;
            float edgeFade = (float)(smooth(depth / 0.15) * smooth((1.0 - depth) / 0.18));
            for (int i = 0; i < POINTS; i++) {
                double a = TAU * i / POINTS + twist;
                double jag = 1.0 + 0.12 * Math.sin(a * 5.0 + depth * 7.0)
                        + 0.075 * Math.cos(a * 9.0 - depth * 4.0);
                double x = cx + Math.cos(a) * radius * 1.37 * jag;
                double y = cy + Math.sin(a) * radius * jag;
                int size = Math.max(1, (int)Math.round(radius * 0.075));
                // No randomized flicker: brighter fragments keep their
                // position along each ring, drifting with the same motion.
                int colour = COLOURS[(i / 3 + ring) % COLOURS.length];
                float alpha = intensity * edgeFade * (i % 3 == 0 ? 0.86F : 0.40F);
                pixel(g, w, h, x, y, size, argb(colour, alpha));
                if (i % 4 == 0) {
                    double outer = 1.0 + 0.12 * Math.sin(i * 1.8 + depth);
                    pixel(g, w, h, cx + (x - cx) * outer, cy + (y - cy) * outer,
                            Math.max(1, size / 2), argb(0x8EDFF3, alpha * 0.60F));
                }
            }
        }
        // Sparse flecks stream past the viewer with stable individual
        // trajectories. Each fades in and out at its wrapping depth.
        for (int i = 0; i < MOTES; i++) {
            double depth = 1.0 - fract(i * 0.61803398875 + t * (0.015 + (i % 4) * 0.003));
            double a = i * 2.3999632297 + t * 0.006;
            double r = base * (0.055 + (i % 7) * 0.012) / (0.065 + depth);
            float fade = (float)(smooth(depth / 0.12) * smooth((1.0 - depth) / 0.20));
            int size = Math.max(1, (int)Math.round(base * 0.0035 / (0.25 + depth)));
            pixel(g, w, h, cx + Math.cos(a) * r * 1.5, cy + Math.sin(a) * r,
                    size, argb(COLOURS[i % COLOURS.length], intensity * fade * 0.78F));
        }

        // Slow wash rather than a flash. The final frame is white, with
        // the server retaining ownership of the departure and disconnect.
        if (white > 0F) g.fill(0, 0, w, h, argb(0xFFFFFF, white));
    }

    private static void pixel(GuiGraphics g, int w, int h, double x, double y,
                              int size, int colour) {
        if ((colour >>> 24) == 0) return;
        int left = (int)Math.floor(x - size * 0.5);
        int top = (int)Math.floor(y - size * 0.5);
        int right = Math.min(w, left + size);
        int bottom = Math.min(h, top + size);
        left = Math.max(0, left);
        top = Math.max(0, top);
        if (right > left && bottom > top) g.fill(left, top, right, bottom, colour);
    }

    private static float clamp(float v) { return Math.max(0F, Math.min(1F, v)); }
    private static double fract(double v) { return v - Math.floor(v); }
    private static double smooth(double v) {
        double x = Math.max(0.0, Math.min(1.0, v));
        return x * x * (3.0 - 2.0 * x);
    }
    private static int argb(int rgb, float opacity) {
        return (Math.round(255F * clamp(opacity)) << 24) | (rgb & 0xFFFFFF);
    }
}
