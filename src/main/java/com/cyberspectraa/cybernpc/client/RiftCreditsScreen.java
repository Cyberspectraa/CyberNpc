package com.cyberspectraa.cybernpc.client;

import com.cyberspectraa.cybernpc.network.RiftCreditsPacket;
import com.cyberspectraa.cybernpc.registry.ModSounds;
import com.cyberspectraa.cybernpc.rift.RiftFinaleService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;

/**
 * Credits in the style of Minecraft's own ending: a few quiet cards, then one
 * steady scrolling credit roll. A restrained pixel-art passage connects
 * the jump, credits and final white-out without obscuring the text.
 *
 * The dedicated server controls the jump transition and 78-second finale, player
 * invisibility, the saved departure and the final disconnect.
 */
public final class RiftCreditsScreen extends Screen {
    private static final int INTRO_END = 150;
    private static final int STATS_END = 320;
    private static final int PEOPLE_END = 500;
    private static final int THANKS_END = 600;
    private static final int ROLL_END = 1240;
    private static final int END = RiftFinaleService.OUTRO_TICKS;
    // The existing teaser includes its own quiet lead-in. Start it at the
    // beginning of the exit rather than adding another second of silence.
    private static final int TEASER_TICK = END + 60;

    private record CreditEntry(String name, String description) {}
    private record CreditGroup(String title, CreditEntry[] entries) {}

    private static final CreditGroup[] GROUPS = {
            new CreditGroup("RESOURCE PACKS", new CreditEntry[]{
                    new CreditEntry("Fresh Animations", "Mob animation resource pack"),
                    new CreditEntry("Fresh Animations: Player Extension",
                            "Player animation resource pack"),
                    new CreditEntry("Just Expressions", "Expression resource pack")
            }),
            new CreditGroup("MODS", new CreditEntry[]{
                    new CreditEntry("Epic Knights: Shields, Armor and Weapons",
                            "Medieval equipment mod"),
                    new CreditEntry("Skin Layers 3D", "3D player-skin mod"),
                    new CreditEntry("Photon", "Visual effects mod"),
                    new CreditEntry("Iron's Spells 'n Spellbooks", "Magic mod")
            }),
            new CreditGroup("TOOLS & WEBSITES", new CreditEntry[]{
                    new CreditEntry("Blockbench", "3D modelling tool"),
                    new CreditEntry("Voice Studio", "Voice and audio tool"),
                    new CreditEntry("StarlightSkins", "Minecraft skin creator"),
                    new CreditEntry("Pixabay", "Stock media website")
            }),
            new CreditGroup("MUSIC", new CreditEntry[]{
                    new CreditEntry("AtlasAudio", "Outro soundtrack via Pixabay")
            }),
            new CreditGroup("SOUND EFFECTS", new CreditEntry[]{
                    new CreditEntry("couchHero (Freesound)", "Portal_Idle - Pixabay"),
                    new CreditEntry("DRAGON-STUDIO", "Sci-fi Portal Jump 05 - Pixabay")
            })
    };

    private final RiftCreditsPacket summary;
    private SimpleSoundInstance backgroundMusic;
    private SimpleSoundInstance jumpSound;
    private boolean jumpPlayed;
    private boolean musicStarted;
    private SimpleSoundInstance teaserSound;
    private boolean teaserPlayed;
    private int elapsed = -RiftFinaleService.JUMP_TICKS;

    private RiftCreditsScreen(RiftCreditsPacket summary) {
        super(Component.literal("Fractured Island - Credits"));
        this.summary = summary;
    }

    public static void open(RiftCreditsPacket summary) {
        RiftAmbientSounds.stopAll();
        Minecraft.getInstance().setScreen(new RiftCreditsScreen(summary));
    }

    /** The server may cancel a retest without leaving audio or a locked GUI. */
    public static void closeFromServer() {
        Minecraft client = Minecraft.getInstance();
        if (client.screen instanceof RiftCreditsScreen) {
            client.setScreen(null);
        }
    }

    @Override
    protected void init() {
        super.init();
        if (!jumpPlayed && elapsed < 0) {
            jumpPlayed = true;
            Minecraft client = Minecraft.getInstance();
            client.getMusicManager().stopPlaying();
            jumpSound = SimpleSoundInstance.forUI(ModSounds.RIFT_JUMP.get(), 1.0F, 0.9F);
            client.getSoundManager().play(jumpSound);
        }
    }

    private void startMusic(Minecraft client) {
        if (musicStarted) return;
        musicStarted = true;
        if (jumpSound != null) {
            client.getSoundManager().stop(jumpSound);
            jumpSound = null;
        }
        client.getMusicManager().stopPlaying();
        backgroundMusic = SimpleSoundInstance.forMusic(ModSounds.RIFT_OUTRO_MUSIC.get());
        client.getSoundManager().play(backgroundMusic);
    }

    @Override
    public void removed() {
        if (jumpSound != null) {
            Minecraft.getInstance().getSoundManager().stop(jumpSound);
            jumpSound = null;
        }
        if (backgroundMusic != null) {
            Minecraft.getInstance().getSoundManager().stop(backgroundMusic);
            backgroundMusic = null;
        }
        if (teaserSound != null) {
            Minecraft.getInstance().getSoundManager().stop(teaserSound);
            teaserSound = null;
        }
        super.removed();
    }

    @Override
    public void tick() {
        elapsed++;
        Minecraft client = Minecraft.getInstance();
        if (elapsed < 0) return;
        if (elapsed < END && !musicStarted) startMusic(client);
        if (elapsed >= END && backgroundMusic != null) {
            client.getSoundManager().stop(backgroundMusic);
            backgroundMusic = null;
        }
        if (!teaserPlayed && elapsed >= TEASER_TICK) {
            teaserPlayed = true;
            client.getMusicManager().stopPlaying();
            teaserSound = SimpleSoundInstance.forUI(ModSounds.RIFT_TEASER.get(), 1.0F, 0.8F);
            client.getSoundManager().play(teaserSound);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float time = elapsed + Math.max(0F, Math.min(1F, partialTick));
        RiftUiStyle.background(graphics, width, height);

        if (time < 0F) {
            // Already moving through the void while the jump audio plays.
            // The last 18 ticks blend into the same background as the title.
            float strength = 0.10F + 0.90F * RiftUiStyle.smooth(-time / 18F);
            RiftPassageEffect.draw(graphics, width, height, time, strength, 0F);
            return;
        }
        if (time >= END) {
            float exit = time - END;
            // The roar's quiet lead-in gives the eye time to follow the
            // tunnel before it brightens. End on white, never a black hold.
            float white = exit < 80F
                    ? 0.72F * RiftUiStyle.smooth(exit / 80F)
                    : 0.72F + 0.28F * RiftUiStyle.smooth((exit - 80F) / 72F);
            RiftPassageEffect.draw(graphics, width, height, time, 1F, white);
            return;
        }

        // Keep the void faint and unobtrusive behind the existing credit
        // cards. Gradually restore the full passage behind the farewell.
        float strength = 0.10F + 0.90F * RiftUiStyle.smooth((time - (END - 28F)) / 28F);
        RiftPassageEffect.draw(graphics, width, height, time, strength, 0F);
        // Exactly one credit card at a time; the tunnel carries each cut.
        if (time < INTRO_END) {
            opening(graphics, RiftUiStyle.cardOpacity(time, 0, INTRO_END));
        } else if (time < STATS_END) {
            statistics(graphics, RiftUiStyle.cardOpacity(time, INTRO_END, STATS_END));
        } else if (time < PEOPLE_END) {
            townsfolk(graphics, RiftUiStyle.cardOpacity(time, STATS_END, PEOPLE_END));
        } else if (time < THANKS_END) {
            thanks(graphics, RiftUiStyle.cardOpacity(time, PEOPLE_END, THANKS_END));
        } else if (time < ROLL_END) {
            roll(graphics, time, RiftUiStyle.cardOpacity(time, THANKS_END, ROLL_END));
        } else if (time < END) {
            farewell(graphics, RiftUiStyle.cardOpacity(time, ROLL_END, END));
        }

        if (time < END - 24F) RiftUiStyle.footer(graphics, font, width, height);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void opening(GuiGraphics graphics, float opacity) {
        text(graphics, height / 2 - 21, "THE FRACTURED ISLAND",
                RiftUiStyle.HEADING, opacity);
        text(graphics, height / 2 + 9, "Thank you for playing.",
                RiftUiStyle.TEXT, opacity);
        text(graphics, height / 2 + 31, "A CYBERSPECTRA SERIES",
                RiftUiStyle.DETAIL, opacity);
    }

    private void statistics(GuiGraphics graphics, float opacity) {
        int y = height / 2;
        text(graphics, y - 51, "YOUR TIME HERE", RiftUiStyle.HEADING, opacity);
        text(graphics, y - 17, "Time played: " + playtime(summary.playTicks()),
                RiftUiStyle.TEXT, opacity);
        text(graphics, y + 6, "Creatures defeated: " + summary.mobKills(),
                RiftUiStyle.TEXT, opacity);
        text(graphics, y + 29, "Deaths: " + summary.deaths(),
                RiftUiStyle.TEXT, opacity);
    }

    private void townsfolk(GuiGraphics graphics, float opacity) {
        int y = height / 2;
        text(graphics, y - 57, "THE PEOPLE YOU MET", RiftUiStyle.HEADING, opacity);
        text(graphics, y - 28, "Conversations with the Seven: " + summary.conversations(),
                RiftUiStyle.TEXT, opacity);
        text(graphics, y - 6, "Most visited: " + summary.favouriteName(),
                RiftUiStyle.TEXT, opacity);
        text(graphics, y + 12, summary.favouriteVisits() + " visits",
                RiftUiStyle.DETAIL, opacity);
        if (!summary.runnerUpName().isBlank() && summary.runnerUpVisits() > 0) {
            text(graphics, y + 30, "Also visited: " + summary.runnerUpName(),
                    RiftUiStyle.DETAIL, opacity);
        }
        text(graphics, y + 49, "Town friendships: " + summary.friends() + " / 7",
                RiftUiStyle.DETAIL, opacity);
    }

    private void thanks(GuiGraphics graphics, float opacity) {
        int y = height / 2;
        text(graphics, y - 24, "THANK YOU", RiftUiStyle.HEADING, opacity);
        text(graphics, y + 5, "For spending your time here.",
                RiftUiStyle.TEXT, opacity);
        text(graphics, y + 28, "And for making it to the Rift.",
                RiftUiStyle.DETAIL, opacity);
    }

    /**
     * Classic vertically scrolling credits. Movement uses a fractional render
     * tick, not integer text coordinates or one-page-at-a-time jumps.
     *
     * Starting below the viewing area and ending above it ensures every entry
     * passes through the visible window at the same steady rate.
     */
    private void roll(GuiGraphics graphics, float time, float opacity) {
        if (opacity <= 0.01F) return;
        int top = Math.max(46, Math.min(62, height / 5));
        int bottom = Math.max(top + 32, height - 40);
        int middle = width / 2;
        int totalHeight = rollHeight();

        // A scroll from below the clipping window to completely above it.
        float progress = Math.max(0F, Math.min(1F,
                (time - THANKS_END) / (ROLL_END - THANKS_END)));
        float travel = totalHeight + bottom - top + 28F;
        float origin = bottom + 10F - progress * travel;

        text(graphics, top - 25, "CREDITS", RiftUiStyle.HEADING, opacity);
        graphics.enableScissor(0, top, width, bottom);
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0F, origin, 0F);
            int y = 0;
            for (CreditGroup group : GROUPS) {
                RiftUiStyle.centered(graphics, font, width, middle, y,
                        group.title(), RiftUiStyle.HEADING, opacity);
                y += 29;
                for (CreditEntry entry : group.entries()) {
                    RiftUiStyle.centered(graphics, font, width, middle, y,
                            entry.name(), RiftUiStyle.TEXT, opacity);
                    RiftUiStyle.centered(graphics, font, width, middle, y + 12,
                            entry.description(), RiftUiStyle.DETAIL, opacity);
                    y += 30;
                }
                y += 17;
            }
        } finally {
            graphics.pose().popPose();
            graphics.disableScissor();
        }
    }

    private static int rollHeight() {
        int height = 0;
        for (CreditGroup group : GROUPS) {
            height += 29 + 30 * group.entries().length + 17;
        }
        return height;
    }

    private void farewell(GuiGraphics graphics, float opacity) {
        int y = height / 2;
        text(graphics, y - 33, "BEYOND THE RIFT", RiftUiStyle.HEADING, opacity);
        text(graphics, y - 5, "The island is behind you now.",
                RiftUiStyle.TEXT, opacity);
        text(graphics, y + 16, "What waits on the other side?",
                RiftUiStyle.TEXT, opacity);
        text(graphics, y + 45, "TO BE CONTINUED",
                RiftUiStyle.DETAIL, opacity);
    }

    private void text(GuiGraphics graphics, int y, String value, int color, float opacity) {
        RiftUiStyle.centered(graphics, font, width, width / 2,
                y, value, color, opacity);
    }

    private static String playtime(int ticks) {
        long minutes = Math.max(0L, ticks / 1200L);
        return minutes / 60L + "h " + minutes % 60L + "m";
    }

    @Override
    public void onClose() {
        // No Escape skip. The server ends or resets the farewell.
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
