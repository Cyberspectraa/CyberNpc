package com.cyberspectraa.cybernpc.client;

import com.cyberspectraa.cybernpc.client.render.RiftVisualStyle;
import com.cyberspectraa.cybernpc.rift.RiftFinaleService;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * A Minecraft pixel-art dimensional passage. The animated wall atlas is made
 * from the actual Rift's palette and interior pixels, with warped, connected
 * bands of energy rather than dotted UI circles. The in-world fragment
 * texture and colours are reused here. No custom shader or world entities.
 */
final class RiftPassageEffect {
    private static final ResourceLocation WALLS =
            new ResourceLocation("cybernpc", "textures/gui/rift_passage.png");
    private static final ResourceLocation EXIT =
            new ResourceLocation("cybernpc", "textures/gui/rift_exit.png");
    private static final int FRAME = 128;
    private static final int COLUMNS = 8;
    private static final int FRAMES = 32;
    private static final int ATLAS_WIDTH = FRAME * COLUMNS;
    private static final int ATLAS_HEIGHT = FRAME * (FRAMES / COLUMNS);
    private static final int MOTES = 28;

    private RiftPassageEffect() {}

    static void draw(GuiGraphics g, int w, int h, float time, float strength, float white) {
        if (w <= 0 || h <= 0) return;
        float intensity = clamp(strength);
        float exit = clamp(white);
        double t = time + RiftFinaleService.JUMP_TICKS;
        int side = Math.max(w, h);
        int left = (w - side) / 2;
        int top = (h - side) / 2;
        int frame = Math.floorMod((int)Math.floor(t / 2.0), FRAMES);
        int u = (frame % COLUMNS) * FRAME;
        int v = (frame / COLUMNS) * FRAME;

        // Keep the low-resolution artwork sharp and preserve its aspect
        // ratio on wide screens. Dim the whole passage behind credit cards.
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            g.setColor(1F, 1F, 1F, intensity);
            g.blit(WALLS, left, top, side, side, (float)u, (float)v,
                    FRAME, FRAME, ATLAS_WIDTH, ATLAS_HEIGHT);

            drawFragments(g, w, h, t, intensity * (1F - exit * 0.75F));

            // Match the icy point already drawn at the distant end of the
            // tunnel. During the roar it approaches the viewer instead of
            // abruptly covering the whole scene with a white rectangle.
            if (exit > 0F) {
                float approach = RiftUiStyle.smooth(exit);
                int diameter = Math.max(1, Math.round(side * (0.14F + 3.6F * approach * approach)));
                g.setColor(1F, 1F, 1F, intensity * RiftUiStyle.smooth(exit * 4F));
                g.blit(EXIT, (w - diameter) / 2, (h - diameter) / 2,
                        diameter, diameter, 0F, 0F, 64, 64, 64, 64);
            }
        } finally {
            g.setColor(1F, 1F, 1F, 1F);
            RenderSystem.disableBlend();
        }

        // The last portion of the arrival is a steady, gentle white-out,
        // including a brief white hold before the server disconnects.
        float wash = RiftUiStyle.smooth((exit - 0.72F) / 0.28F);
        if (wash > 0F) g.fill(0, 0, w, h, (Math.round(255F * wash) << 24) | 0xFFFFFF);
    }

    private static void drawFragments(GuiGraphics g, int w, int h, double t, float intensity) {
        double base = Math.max(w, h);
        for (int i = 0; i < MOTES; i++) {
            // Fixed deterministic trajectories; no per-frame random flashing.
            double depth = 1.0 - fract(i * 0.61803398875 + t * (0.014 + (i % 4) * 0.003));
            double angle = i * 2.3999632297 + t * 0.005 + depth * 0.45;
            double radius = base * (0.045 + (i % 6) * 0.011) / (0.055 + depth);
            double x = w * 0.5 + Math.cos(angle) * radius;
            double y = h * 0.5 + Math.sin(angle) * radius;
            float fade = (float)(smooth(depth / 0.12) * smooth((1.0 - depth) / 0.20));
            float alpha = intensity * fade * 0.84F;
            if (alpha < 0.015F) continue;
            int size = Math.max(1, (int)Math.round(base * 0.0034 / (0.14 + depth)));
            int px = (int)Math.round(x - size * 0.5);
            int py = (int)Math.round(y - size * 0.5);
            if (px + size <= 0 || py + size <= 0 || px >= w || py >= h) continue;

            int color = RiftVisualStyle.fragmentColor(i);
            g.setColor(((color >> 16) & 255) / 255F,
                    ((color >> 8) & 255) / 255F, (color & 255) / 255F, alpha);
            g.blit(RiftVisualStyle.FRAGMENT, px, py, size, size, 0F, 0F, 1, 1, 1, 1);
        }
    }

    private static float clamp(float v) { return Math.max(0F, Math.min(1F, v)); }
    private static double fract(double v) { return v - Math.floor(v); }
    private static double smooth(double v) {
        double x = Math.max(0.0, Math.min(1.0, v));
        return x * x * (3.0 - 2.0 * x);
    }
}
