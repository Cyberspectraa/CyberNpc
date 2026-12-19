# Town movement and the NPC Routine Tool

## Town boundary

An active pair of Spawn Wards defines the town in that dimension. The boundary includes both corner columns at every height. Existing residents use it immediately. A resident already outside tries to walk back through loaded terrain. Leave an accessible route into town.

- Unassigned residents take short walks inside the ward. The seven named characters can do this even if their original eggs disabled random wandering.
- Guards patrol from their current location throughout the ward. They ignore outside alarms and targets. They still need open routes through gates and streets.
- The Pope keeps his church and welcome duties. Keep the intro arrival and Pope waiting positions inside the ward. The guild receptionist and shopkeeper return to their recorded posts after being displaced. These posts initially use the position where each service NPC was registered.
- The courier can cross the ward for deliveries. Wild NPCs and zombie NPCs have no resident routine. The existing hostile entry rule still applies to zombies.
- Following a player stops if the player leaves town. A Rift must be inside the ward for a resident to follow someone to it. Daytime workers need to finish their shift before following.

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

## Church returns and automatic beds (0.45.39)

A death schedules the Main Seven, other ordinary Main/Town residents and existing service roles for an arrival at the saved intro point. If no intro arrival exists, the previous CyberServer or world spawn is used. Keep the arrival inside town with clear headroom. The light starts after 120 server ticks and the NPC returns 27 ticks later. If the church is unloaded or obstructed, the request stays queued and retries. CyberServer supplies the golden effect. A brief vanilla light column works without it.

An ordinary resident keeps their original UUID, equipment, daytime block and bed. The return leaves their service ID empty so they remain eligible for normal dialogue and the Rift. Permanent admin removal, Rift departure, Wild NPC deaths and zombie NPC deaths do not schedule a return. A character lost before this update has no new death snapshot to restore.

With a complete ward, ordinary Main and Town residents without a bed check nearby loaded chunks every ten seconds. They look within 96 blocks, prefer nearby beds with room to stand, and respect both ward edges and existing claims. A bed is assigned to only one resident. Occupied beds, villager reservations, beds registered as building points, nearby Wild claims, and online players' respawn beds are excluded. The search cannot identify unoccupied beds belonging to offline players exclusively from their offline spawn data.

Manual assignments take priority. Assigning a bed with the Routine Tool makes that choice permanent until you clear or replace it. Clearing it allows automatic selection again. Breaking an automatically claimed bed frees the resident to choose another. An automatic bed that repeatedly fails local pathfinding is skipped for a minute. Guards, the courier and other service roles keep their duties.

During the day, an assigned resident holds the selected floor tile or stands beside the workstation. They return after a push and can defend themselves in melee range without chasing. They will not follow a player during their shift. Shopkeepers and receptionists call for guards from their desks. With no daytime assignment, residents can still roam the ward.

### Additional checks on a test world

1. Put two free beds and one occupied bed inside a complete ward. Spawn two ordinary residents. At night check that they use different beds. Assign one bed manually, break the other and provide a replacement. Restart and check both choices.
2. Assign a floor block and a workbench. During the day push both residents one tile away and open and close dialogue. Confirm that they hold their posts again. Change to night, then back to day.
3. Record a named resident's identity, equipment, bed and daytime block. Cause a normal combat death. Check the church light and one return, then check their scheduled walk and equipment. Repeat with the church unloaded, then return to the church.
4. Confirm that a removed NPC and a Rift departure stay gone. Check one guard return, a courier delivery and a Pope greeting. Check that a Wild NPC does not join the return queue.
