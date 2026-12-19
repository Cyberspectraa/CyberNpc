# Wild NPC natural spawning

Existing vanilla biome spawning and bounded expedition fallback remain enabled in the Overworld and Nether. Groups retain the 2–4 / 2–3 sizes and habitat, class and progression rules. No automatic campfire placement. Existing campfires remain untouched.

## Spawn town

The existing wild NPC exclusions remain in effect at all heights. They cover a 192-block radius around world spawn and the configured arrival by default, plus the registered spawn_town landmark with a 64-block margin. Bell and home exclusions are unchanged. There is no visible particle boundary.

## Spawn Ward

In Creative as an operator, place two **Spawn Ward** blocks from the CyberLife tab at opposite corners. Both corner columns count, from the bottom of the dimension to the top. Different heights and either placement order work. There is one independent pair per dimension. The item ID is `cybernpc:spawn_ward`.

Right-click either corner to see both positions. Break one to switch protection off and place a replacement to resize it. Remove both to start over. The corners can stay buried or unloaded. There is no crafting recipe, particle curtain or extra command.

The rectangle blocks automatic mob spawns, including animals and supplemental wild NPC groups. Existing animals, owned pets, breeding, spawn eggs and authored NPC placement remain available. Hostile mobs are turned back at the edge, including hostile mobs you place yourself. Existing hostiles can leave. The ward tries to move them to safe ground just outside if it is loaded. It never deletes them or loads distant chunks to move them.

Blasts originating inside are cancelled. Outside explosions still work outside but skip protected blocks and entities inside, including both corners. This uses Forge explosion events. Other mods that edit blocks directly can bypass those events.

### In-game checks

- Place opposite corners at different heights, across zero and in different chunks. Test placement of a third corner and use by a non-operator.
- Check animals, monsters, spawners and Wild NPC expeditions inside and outside. Check breeding, a pet, and a town NPC egg.
- Lure a zombie across each side, try an Enderman teleport and set off TNT from inside and one block outside. Check protected ground, buildings and a player on the edge.
- Restart, unload a corner, then break and replace one corner. Check another dimension and revisit spawn holding the Town Register. No cyan edge should be visible.
