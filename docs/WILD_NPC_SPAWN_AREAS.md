# Natural Wild NPC encounters

Wild NPCs use vanilla biome-modifier spawning and the existing bounded expedition fallback in the Overworld and Nether. Groups remain 2–4 in the Overworld and 2–3 in the Nether (terrain can reduce a group). Existing habitat/race/class rules are unchanged. No natural campfire is placed; existing campfires are untouched and NPCs may still cook at available fires.

## Protect a spawn town

1. At one corner: `/cadmin area start`
2. At the opposite corner: `/cadmin area finish spawn_town Spawn Town`
3. `/cadmin area protect spawn_town` — default 64 block margin on every side. Optional explicit margin: `/cadmin area protect spawn_town 96` (0–512).
4. `/cadmin area check` reports whether natural Wild NPC spawning is excluded at the current position. `/cadmin area list` shows stored protection margins. `/cadmin area unprotect spawn_town` removes explicit protection.

Protection uses the registered area's X/Z footprint plus distance to its boundary, in the same dimension at all heights. It protects caves and rooftops, persists with world SavedData, and does not require a marker block. Existing 192-block world-spawn and intro-arrival exclusions and legacy registered town/home protections remain. Removing an area also removes its protection. Other landmarks are not protected unless explicitly selected. Spawn eggs and commands remain usable.

This controls natural spawning, not movement of NPCs already alive. No existing NPCs or campfires are deleted. Mob spawning must be enabled. The fallback performs bounded checks only in loaded chunks. Check outside every protected area and explore with non-spectator players to test.
