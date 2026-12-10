package com.cyberspectraa.cybernpc.client;

import com.cyberspectraa.cybernpc.economy.CurrencyValue;
import com.cyberspectraa.cybernpc.network.CyberNpcNetwork;
import com.cyberspectraa.cybernpc.network.ShopSnapshotPacket;
import com.cyberspectraa.cybernpc.network.ShopTradePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Compact vanilla-style shop ledger: a merchant name, player wallet,
 * Minecraft item sprites, prices, quantities and separate Buy/Sell tabs.
 *
 * Client is only a viewer; the server owns offers, sessions and transactions.
 */
public final class NpcShopScreen extends Screen {
    private static final int TEXT = NpcUiStyle.TEXT;
    private static final int SUBTEXT = NpcUiStyle.MUTED;
    private static final int INK = NpcUiStyle.INK;
    private static final int PRICE = 0xFF6A4B2B;

    private final ShopSnapshotPacket snapshot;
    private final boolean selling;
    private int page;
    private final List<Button> rowButtons = new ArrayList<>();
    private int panelX, panelY, panelW, panelH, rows;
    private boolean waiting;
    private int waitingTicks;

    private NpcShopScreen(ShopSnapshotPacket snapshot, boolean selling, int page) {
        super(Component.literal("Shopkeeper"));
        this.snapshot = snapshot;
        this.selling = selling;
        this.page = page;
    }

    public static void show(ShopSnapshotPacket snapshot) {
        Minecraft client = Minecraft.getInstance();
        if (client.screen instanceof NpcShopScreen old
                && old.snapshot.npcId() == snapshot.npcId()) {
            client.setScreen(new NpcShopScreen(snapshot, old.selling, old.page));
        } else {
            client.setScreen(new NpcShopScreen(snapshot, false, 0));
        }
    }

    public static void closeFromServer(String message) {
        Minecraft client = Minecraft.getInstance();
        if (client.screen instanceof NpcShopScreen) client.setScreen(null);
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal(message), false);
        }
    }

    private List<ShopSnapshotPacket.Line> stock() {
        return selling ? snapshot.sell() : snapshot.buy();
    }

    private int pageCount() {
        return Math.max(1, (stock().size() + rows - 1) / rows);
    }

    @Override
    protected void init() {
        super.init();
        rowButtons.clear();
        rows = Math.max(1, Math.min(5, (height - 120) / 28));
        page = Math.max(0, Math.min(page, pageCount() - 1));
        panelW = Math.min(302, Math.max(176, width - 18));
        panelH = 104 + rows * 28;
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        Button buyTab = addRenderableWidget(Button.builder(Component.literal("Buy"),
                b -> changeTab(false)).bounds(panelX + 10, panelY + 26, 52, 20).build());
        Button sellTab = addRenderableWidget(Button.builder(Component.literal("Sell"),
                b -> changeTab(true)).bounds(panelX + 67, panelY + 26, 52, 20).build());
        buyTab.active = selling;
        sellTab.active = !selling;

        int start = Math.min(page, pageCount() - 1) * rows;
        for (int i = 0; i < rows; i++) {
            int absoluteIndex = start + i;
            Button button = Button.builder(Component.literal(selling ? "Sell" : "Buy"),
                    b -> trade(absoluteIndex))
                    .bounds(panelX + panelW - 60, panelY + 52 + 28 * i, 49, 20)
                    .build();
            button.active = absoluteIndex < stock().size() && !waiting;
            button.visible = absoluteIndex < stock().size();
            if (button.active) {
                ShopSnapshotPacket.Line offer = stock().get(absoluteIndex);
                button.setTooltip(Tooltip.create(Component.literal(offer.count() + " x "
                        + offer.item().getHoverName().getString() + " - "
                        + CurrencyValue.formatCoins(offer.price()))));
            }
            rowButtons.add(addRenderableWidget(button));
        }

        Button back = addRenderableWidget(Button.builder(Component.literal("<"),
                b -> changePage(-1)).bounds(panelX + 12, panelY + panelH - 24, 22, 18).build());
        Button next = addRenderableWidget(Button.builder(Component.literal(">"),
                b -> changePage(1)).bounds(panelX + 38, panelY + panelH - 24, 22, 18).build());
        back.active = page > 0;
        next.active = page + 1 < pageCount();
        addRenderableWidget(Button.builder(Component.literal("Done"),
                b -> onClose()).bounds(panelX + panelW - 70,
                        panelY + panelH - 25, 58, 20).build());
    }

    private void changeTab(boolean tab) {
        if (waiting || selling == tab) return;
        Minecraft.getInstance().setScreen(new NpcShopScreen(snapshot, tab, 0));
    }

    private void changePage(int direction) {
        if (waiting) return;
        int nextPage = page + direction;
        if (nextPage >= 0 && nextPage < pageCount()) {
            Minecraft.getInstance().setScreen(new NpcShopScreen(snapshot, selling, nextPage));
        }
    }

    private void trade(int index) {
        if (waiting || index < 0 || index >= stock().size()) return;
        waiting = true;
        for (Button button : rowButtons) button.active = false;
        CyberNpcNetwork.CHANNEL.sendToServer(
                new ShopTradePacket(snapshot.npcId(), selling, index));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Match the dialogue UI's actual Minecraft wood and book textures.
        NpcUiStyle.drawWoodPanel(graphics, panelX, panelY, panelW, panelH);
        NpcUiStyle.paperPanel(graphics, panelX + 8, panelY + 50,
                panelW - 16, rows * 28 + 1);

        String merchantTitle = font.plainSubstrByWidth(snapshot.merchant() + "'s Shop",
                Math.max(60, panelW - 24));
        graphics.drawString(font, merchantTitle, panelX + 10, panelY + 8, TEXT, false);
        String wallet = "Coins: " + CurrencyValue.formatCoins(snapshot.wallet());
        graphics.drawString(font, font.plainSubstrByWidth(wallet,
                Math.max(1, panelW - 139)), panelX + 129, panelY + 32, SUBTEXT, false);

        List<ShopSnapshotPacket.Line> stock = stock();
        int pageIndex = Math.min(page, pageCount() - 1);
        int start = pageIndex * rows;
        for (int i = 0; i < rows && i + start < stock.size(); i++) {
            ShopSnapshotPacket.Line offer = stock.get(start + i);
            int x = panelX + 11, y = panelY + 52 + 28 * i;
            // Recessed pixel-art inventory slot, not a floating card.
            graphics.fill(x, y + 1, x + 20, y + 21, 0xFF8D693F);
            graphics.fill(x + 1, y + 2, x + 19, y + 20, 0xFFC8A575);
            graphics.fill(x + 1, y + 20, x + 20, y + 21, 0xFFF1D6A5);
            graphics.renderItem(offer.item(), x + 2, y + 2);
            String label = offer.count() + " x " + offer.item().getHoverName().getString();
            graphics.drawString(font, font.plainSubstrByWidth(label,
                    Math.max(42, panelW - 106)), x + 25, y + 2, INK, false);
            graphics.drawString(font,
                    font.plainSubstrByWidth(CurrencyValue.formatCoins(offer.price()),
                            Math.max(42, panelW - 106)), x + 25, y + 13, PRICE, false);
            if (i + 1 < rows && i + start + 1 < stock.size()) {
                graphics.fill(panelX + 12, y + 25, panelX + panelW - 12, y + 26, 0x668D693F);
            }
        }
        if (stock.isEmpty()) {
            // drawCenteredString always enables the vanilla drop shadow.
            // Centre the plain text ourselves so parchment labels stay crisp.
            String empty = selling ? "This shop isn't buying anything yet."
                    : "This shop has no goods listed yet.";
            empty = font.plainSubstrByWidth(empty, Math.max(1, panelW - 24));
            graphics.drawString(font, empty, panelX + (panelW - font.width(empty)) / 2,
                    panelY + 58, INK, false);
        }
        String message = waiting ? "Trading..."
                : (snapshot.message().isBlank()
                ? (selling ? "Sell items from your inventory." : "Buy using physical coins.")
                : snapshot.message());
        graphics.drawString(font, font.plainSubstrByWidth(message,
                Math.max(80, panelW - 20)), panelX + 10, panelY + panelH - 39,
                SUBTEXT, false);
        graphics.drawString(font, (pageIndex + 1) + "/" + pageCount(),
                panelX + 67, panelY + panelH - 20, SUBTEXT, false);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void tick() {
        if (waiting && ++waitingTicks >= 160) {
            closeFromServer("The Shopkeeper did not respond. Please try again.");
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
