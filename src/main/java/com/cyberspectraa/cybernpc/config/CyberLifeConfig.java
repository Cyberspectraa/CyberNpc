package com.cyberspectraa.cybernpc.config;

import com.cyberspectraa.cybernpc.client.DialogueVoiceConfig.Profile;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * One owner for CyberLife's installation settings. Client presentation reads
 * local values; gameplay reads values on the logical server only. Never put
 * Discord credentials or per-world/player state here.
 */
public final class CyberLifeConfig {
    public static final String FILE_NAME = "cyberlife.toml";
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue HUD_ENABLED, HUD_REPLACE, HUD_PREVIEW;
    public static final ForgeConfigSpec.IntValue HUD_X, HUD_Y;
    public static final ForgeConfigSpec.EnumValue<Profile> PLAYER_VOICE;
    public static final ForgeConfigSpec.DoubleValue PLAYER_VOLUME, RIFT_IDLE_VOLUME;
    public static final ForgeConfigSpec.BooleanValue WILD_SPAWNS, WILD_SUPPLEMENTAL, TOWN_EDGE,
            DAILY_STOCK, RIFT_ESCORTS;
    public static final ForgeConfigSpec.IntValue SPAWN_RADIUS, ARRIVAL_RADIUS, TOWN_MARGIN,
            WILD_LOCAL_CAP, DAILY_OFFERS, DAILY_BUNDLES, ESCORT_TRUST, ESCORT_AFFECTION;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Local HUD settings. The dedicated server ignores these.").push("rpg_hud");
        HUD_ENABLED = b.comment("Show the top-left CyberLife HUD.").define("enabled", true);
        HUD_REPLACE = b.comment("Replace vanilla health, hunger, armour and Iron's mana bars.").define("replace_vanilla_bars", true);
        HUD_PREVIEW = b.comment("Show the static player face portrait.").define("show_character_preview", true);
        HUD_X = b.defineInRange("x_offset", 8, 0, 1000);
        HUD_Y = b.defineInRange("y_offset", 8, 0, 1000);
        b.pop();
        b.comment("Local dialogue reply voice; independent of race.").push("dialogue");
        PLAYER_VOICE = b.comment("LOW, HIGH or OFF.").defineEnum("player_voice", Profile.LOW);
        PLAYER_VOLUME = b.defineInRange("player_voice_volume", 0.45D, 0D, 1D);
        b.pop();
        b.comment("Gameplay settings: use the server's copy for multiplayer.").push("wild_npcs");
        WILD_SPAWNS = b.comment("Allow natural Wild NPC spawning; does not remove existing NPCs or disable spawn eggs.").define("natural_spawning", true);
        WILD_SUPPLEMENTAL = b.comment("Allow the extra expedition spawn pass in established worlds.").define("supplemental_expeditions", true);
        WILD_LOCAL_CAP = b.comment("Local cap for supplemental expeditions only; vanilla spawning has its own cap.").defineInRange("supplemental_local_cap", 12, 2, 24);
        b.pop();
        b.push("town");
        SPAWN_RADIUS = b.comment("Protected radius around Overworld spawn, in blocks.").defineInRange("world_spawn_radius", 192, 16, 512);
        ARRIVAL_RADIUS = b.comment("Protected radius around the intro arrival.").defineInRange("intro_arrival_radius", 192, 16, 512);
        TOWN_MARGIN = b.comment("Extra protection around the spawn_town landmark.").defineInRange("spawn_town_margin", 64, 0, 256);
        TOWN_EDGE = b.comment("Show the cyan spawn-town boundary particles only to operators holding a Town Register.").define("show_boundary_particles", true);
        b.pop();
        b.push("shops");
        DAILY_STOCK = b.comment("Add rotating safe goods to shopkeepers; manual offers are unaffected.").define("automatic_daily_stock", true);
        DAILY_OFFERS = b.comment("Number of daily catalogue slots, before filtering duplicate manual offers.").defineInRange("daily_catalogue_slots", 6, 1, 18);
        DAILY_BUNDLES = b.comment("Maximum bundles per automatic item per day; no counters are reset by this setting.").defineInRange("daily_bundles_per_item", 8, 1, 32);
        b.pop();
        b.push("rift");
        RIFT_ESCORTS = b.comment("Allow trusted Main Seven NPCs to follow players toward the Rift.").define("npc_escorts", true);
        ESCORT_TRUST = b.comment("Minimum Trust required for Rift escorts.").defineInRange("escort_min_trust", 2, 2, 10);
        ESCORT_AFFECTION = b.comment("Minimum Affection required for Rift escorts.").defineInRange("escort_min_affection", 1, 1, 10);
        RIFT_IDLE_VOLUME = b.comment("Local portal ambient volume, multiplied by the Minecraft Blocks volume. Zero silences it.").defineInRange("ambient_volume", 0.60D, 0D, 1D);
        b.pop();
        SPEC = b.build();
    }

    private CyberLifeConfig() {}

    /** On first upgrade only, import the two legacy client TOMLs. */
    public static void migrateLegacy() {
        Path directory = FMLPaths.CONFIGDIR.get();
        Path destination = directory.resolve(FILE_NAME);
        Path hud = directory.resolve("cybernpc-hud-client.toml");
        Path voice = directory.resolve("cybernpc-dialogue-client.toml");
        if (Files.exists(destination) || (!Files.isRegularFile(hud) && !Files.isRegularFile(voice))) return;
        Path temporary = null;
        try {
            Files.createDirectories(directory);
            temporary = Files.createTempFile(directory, "cyberlife-migration-", ".toml");
            try (CommentedFileConfig merged = CommentedFileConfig.builder(temporary).sync().build()) {
                merged.load();
                importKeys(hud, merged, "rpg_hud", "enabled", "replace_vanilla_bars",
                        "show_character_preview", "x_offset", "y_offset");
                importKeys(voice, merged, "dialogue", "player_voice", "player_voice_volume");
                merged.save();
            }
            Files.move(temporary, destination);
            LogUtils.getLogger().info("Imported existing CyberNpc client settings into {}", destination);
        } catch (FileAlreadyExistsException ignored) {
            // Never replace an existing CyberLife config.
        } catch (IOException | RuntimeException ex) {
            LogUtils.getLogger().warn("CyberLife config migration could not complete; legacy files remain unchanged: {}", ex.getClass().getSimpleName());
        } finally {
            if (temporary != null) try { Files.deleteIfExists(temporary); } catch (IOException ignored) {}
        }
    }

    private static void importKeys(Path file, CommentedFileConfig destination, String section, String... keys) {
        if (!Files.isRegularFile(file)) return;
        try (CommentedFileConfig old = CommentedFileConfig.builder(file).sync().build()) {
            old.load();
            for (String key : keys) {
                String path = section + "." + key;
                Object value = old.get(path);
                if (value != null) destination.set(path, value);
            }
        } catch (RuntimeException ex) {
            LogUtils.getLogger().warn("Could not migrate legacy config {}: {}", file.getFileName(), ex.getClass().getSimpleName());
        }
    }
}
