# Town movement and the NPC Routine Tool

## Town boundary

An active pair of Spawn Wards defines the town in that dimension. The boundary includes both corner columns at every height. Existing residents use it immediately. A resident already outside tries to walk back through loaded terrain. Leave an accessible route into town.

- Unassigned residents take short walks inside the ward. The seven named characters can do this even if their original eggs disabled random wandering.
- Guards patrol from their current location throughout the ward. They ignore outside alarms and targets. They still need open routes through gates and streets.
- The Pope keeps his church and welcome duties. Keep the intro arrival and Pope waiting positions inside the ward. The guild receptionist and shopkeeper return to their recorded posts after being displaced. These posts initially use the position where each service NPC was registered.
- The courier can cross the ward for deliveries. Wild NPCs and zombie NPCs have no resident routine. The existing hostile entry rule still applies to zombies.
- Following a player stops if the player leaves town. A Rift must be inside the ward for a resident to follow someone to it.

Breaking one corner deactivates the ward until the second corner is placed again. Replacing a corner changes the limits without reassigning anyone. The earlier guard patrol radius applies when no ward is active.

## Daytime spots and beds

As an operator, use the **NPC Routine Tool** from the CyberLife creative tab. Right-click an ordinary Main or Town NPC, then right-click a daytime block or either half of a bed in the same dimension. Keep the NPC loaded when assigning. You can set one of each. Assigning another of the same type replaces the previous choice. Sneak-click the current block to clear it, or sneak-click air to clear only the selection. Service NPCs keep their specialist routines.

The active assignment takes priority over idle walks. During the day the NPC walks to the marker or a nearby standing spot. At night they walk to their own bed before sleeping. Both halves must be inside the ward. An assignment outside the ward is suspended and remains saved. You can replace or clear it while the ward is active.

Long trips use intermediate destinations. Leave walkable access with headroom. Broken markers, occupied beds and blocked routes can delay arrival. The NPC retries without teleporting to the destination. No new chunk tickets, building scans, job registrations or commands are needed.

## In-game checks

1. Load an existing world with an assigned resident. Check a daytime marker more than 40 blocks away, a floor marker and a bed in a room with a wooden door.
2. Change to night during a walk. Confirm the resident reaches the bed and sleeps. Change to day, open and close a conversation, and check they resume walking.
3. Block and reopen the approach. Occupy and release the bed. Confirm the resident retries and never sleeps from a waypoint.
4. Move one ward corner to exclude a marker. Check that the resident returns inside and the tool rejects an outside assignment. Restore the corner and check that the saved marker works again.
5. Check an unassigned character, guard patrols beyond 48 blocks from the original post, an outside alarm, a push at the edge, shop and guild returns, the Pope's greeting and a courier delivery outside town.
6. Verify the ordinary Wild and zombie behaviours, existing spawn and explosion protection, and a restart with the ward still in place.
