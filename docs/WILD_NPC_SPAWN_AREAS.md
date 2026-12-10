# Wild NPC natural spawning

Existing vanilla biome spawning and bounded expedition fallback remain enabled in the Overworld and Nether. Groups retain the 2–4 / 2–3 sizes and habitat, class and progression rules. No automatic campfire placement. Existing campfires remain untouched.

## Automatic spawn-town boundary

No new commands, marker blocks or setup. World spawn and configured intro arrival each have an automatic 192-block horizontal exclusion. If an existing registered landmark has the ID spawn_town, its footprint also has an automatic 64-block margin. Exclusions apply at all heights and in the relevant dimension. The visual boundary is a faint cyan particle curtain visible within about 24 blocks; overlaps are combined. No collision, damage, teleporting, actual barrier block or terrain edits. Players and existing NPCs can cross it. Legacy bell/home exclusions also continue to apply but are not drawn by this spawn-town visual.

Existing area-registration commands are unchanged. No protection management commands were added. Existing NPCs are not removed. Outside the boundary, spawns still depend on suitable terrain, loaded chunks, mob caps and doMobSpawning. Test by exploring outside the boundary; no guarantee of immediate spawns.
