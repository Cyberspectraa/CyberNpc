# CyberLife configuration

Forge generates config/cyberlife.toml on startup on both physical sides. There is one editable CyberLife settings file per installation. In multiplayer the dedicated server controls gameplay; the client copy controls local presentation only. Stop Minecraft/the server before editing, then restart.

The legacy cybernpc-hud-client.toml and cybernpc-dialogue-client.toml are imported on first startup if cyberlife.toml does not already exist. Legacy files are retained as backups, not read after migration. A malformed old file is logged; defaults fill absent/invalid values. Existing cyberlife.toml always takes precedence.

Sections:
- rpg_hud and dialogue: existing HUD, portrait, offsets and player voice.
- wild_npcs: natural spawning, supplemental expeditions, local supplemental cap.
- town: spawn/arrival protection radii, spawn_town landmark margin. The old show_boundary_particles setting is retired. Spawn Ward corners are saved in the world.
- shops: automatic daily stock, catalogue size and per-item bundle cap; existing manual offers and saved sales remain untouched.
- rift: trusted NPC escorts, minimum relationship for escorts (not general friendship), local ambient volume.

Defaults preserve existing gameplay. Race/class/quest content remains in existing authored data and code; no unsupported feature switches. World-specific registrations, character data, shop inventories, postal routing and departure records are world data, not config. CyberServer remains separate; its private Discord bot credentials stay in config/cyberserver/discord-mail.properties (or environment variables), never in a client pack.

Validation: build locally with Forge 1.20.1 / JDK17, test both dedicated and integrated startup, first migration from both old TOMLs, restart after edits, HUD and dialogue, natural versus supplemental spawning, stock and escort thresholds. No actual Forge compile performed here.
