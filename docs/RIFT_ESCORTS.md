# Finale escorts and season handover

## Farewells (0.45.42)

1. Ask a trusted member of the Main Seven to follow. The defaults are Trust 2 and Affection 1. Only one player can lead a given NPC. Work, ward boundaries and the existing escort rules still apply. Keep the route and Rift inside an active town ward.
2. When the NPC sees an intact Rift from within 16 blocks, their escort gets a prompt. Right-click the NPC with the Rift in sight to hear their personal goodbye. You can ask another question, ask them to stay or close the conversation. None of those choices authorises departure.
3. Only the escort can choose **Goodbye. Cross the Rift for good.** The server rechecks the session, leader, friendship and the specific Rift. The NPC walks to the opening. Only physical contact and a successful save record the departure for the whole world. The separate player ending remains unchanged.
4. Active personal quests for that character move to **Chronicle → Missed** on departure or at next login with CyberQuest alpha.29. A completed quest stays completed. An undiscovered one stays hidden.

The seven dialogue profiles in `data/cybernpc/town_dialogue` contain the `rift_follow` and `rift_farewell` scenes. Older packs without them fall back to a shared reply. Following is session-local. Lost leaders, disconnections and invalid relationships cancel it. Admin ledger authorisation remains separate.

## Save data and testing

- The departure index records the leader UUID/name, full NPC snapshot and relationship rows (UUID, last known name, Trust, Affection, Visits, Memories) for online and offline players with recorded relationships. Offline saves are read from the current world's playerdata on departure, with profile-cache name or UUID fallback. If reading fails, departure is cancelled instead of silently discarding relationship data. The operator book lists all seven, leader and up to 250 relationships per NPC; all records remain in the world save. Legacy departures have no invented relationship data.
- Transfer format: world/data/cybernpc_rift_departures.dat, RelationshipSchema=1. Season 2 import not implemented; keep a backup of the world and playerdata. Existing snapshot recovery deletes its corresponding departure record intentionally.
- Teaser starts three seconds after credits, allowing the exit circle to grow first; the original quiet lead-in places the roar around four seconds into the eight-second exit. Full white-out before disconnect; total 83.8 seconds. Same audio and credits.
- Rift appearance remains admin-controlled using the existing Rift item; no automated date/quest trigger until the season ending design is agreed. Escort does not require an open Rift to start.
- Test locally with two friends, refusal, offline players, combat, logout, walls, pathfinding and actual crossing. No Forge build or Minecraft test performed here.
