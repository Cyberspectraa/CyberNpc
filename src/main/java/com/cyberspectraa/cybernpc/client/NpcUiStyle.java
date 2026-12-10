package com.cyberspectraa.cybernpc.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The same vanilla dark-oak and book textures used across NPC interfaces. */
final class NpcUiStyle {
    private static final ResourceLocation WOOD =
            new ResourceLocation("minecraft", "textures/block/dark_oak_planks.png");
    private static final ResourceLocation BOOK =
            new ResourceLocation("minecraft", "textures/gui/book.png");
    static final int INK = 0xFF42301C;
    static final int TEXT = 0xFFF5DFB5;
    static final int MUTED = 0xFFC6A67E;

    private NpcUiStyle() {}

    static void drawWoodPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xF41E160F);
        for (int px = x; px < x + w; px += 16) {
            for (int py = y; py < y + h; py += 16) {
                g.blit(WOOD, px, py, 0, 0,
                        Math.min(16, x + w - px), Math.min(16, y + h - py), 16, 16);
            }
        }
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xD3271E15);
        g.fill(x + 5, y + 5, x + w - 5, y + 7, 0xFF9F7F4F);
    }

    static void paperPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF3F2918);
        for (int xx = x; xx < x + w; xx += 16) {
            for (int yy = y; yy < y + h; yy += 16) {
                int bw = Math.min(16, x + w - xx);
                int bh = Math.min(16, y + h - yy);
                g.blit(BOOK, xx, yy, bw, bh, 57.0F, 66.0F,
                        bw, bh, 256, 256);
            }
        }
        g.fill(x, y, x + w, y + 1, 0xFFC8A575);
        g.fill(x, y + h - 1, x + w, y + h, 0xFF8D693F);
    }

}
