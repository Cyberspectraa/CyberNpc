# Collectible removal and guard appearance

CyberNpc 0.45.23 removes the Choso Plush registry entry, creative listing, display name, renderer and mesh/texture resources. Old saves may contain the removed item; an exact-ID Forge missing-mapping handler permits the obsolete mapping to be abandoned. Old plush stacks are expected to disappear rather than be converted to another item. Back up existing worlds before testing. The legacy personal-quest and server-quest IDs are not renamed because their active definitions were already replaced with lantern/torch tasks and completed quest state depends on those IDs.

Guard helmets are hidden at the Forge armor model hook for the HEAD slot and Guard service role only. All equipment and combat protection are unchanged. Other living NPC armor and zombie rendering remain untouched. Test guards with vanilla and Epic Knights armor, other NPC helmets, an existing world with an old plush stack, and the combined creative tab.
