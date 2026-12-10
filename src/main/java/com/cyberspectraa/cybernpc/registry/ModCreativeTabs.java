package com.cyberspectraa.cybernpc.registry;

import com.cyberspectraa.cybernpc.CyberNpc;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** One gameplay tab, with registry lookup rather than cross-module Java dependencies. */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CyberNpc.MOD_ID);

    public static final RegistryObject<CreativeModeTab> CYBERNPC_TAB =
            TABS.register("cyberlife", () -> CreativeModeTab.builder()
                    .title(Component.literal("CyberLife"))
                    .icon(() -> ModItems.TOWN_REGISTER.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        divider(output, Items.BROWN_STAINED_GLASS_PANE, "CyberNpc - NPCs & world", ChatFormatting.GOLD);
                        // Authored NPCs, service NPCs and wild encounters.
                        output.accept(ModItems.MAIN_NPC_SPAWN_EGG.get());
                        output.accept(ModItems.QUEST_NPC_SPAWN_EGG.get());
                        output.accept(ModItems.WILD_NPC_SPAWN_EGG.get());
                        output.accept(ModItems.BANKER_NPC_SPAWN_EGG.get());
                        output.accept(ModItems.COURIER_NPC_SPAWN_EGG.get());
                        output.accept(ModItems.GUARD_NPC_SPAWN_EGG.get());
                        output.accept(ModItems.POPE_NPC_SPAWN_EGG.get());
                        output.accept(ModItems.GUILD_RECEPTIONIST_NPC_SPAWN_EGG.get());
                        output.accept(ModItems.SHOPKEEPER_NPC_SPAWN_EGG.get());
                        output.accept(ModItems.MASON_NPC_SPAWN_EGG.get());
                        output.accept(ModItems.TOWN_NPC_1_SPAWN_EGG.get());
                        output.accept(ModItems.TOWN_NPC_2_SPAWN_EGG.get());
                        output.accept(ModItems.TOWN_NPC_3_SPAWN_EGG.get());
                        output.accept(ModItems.TOWN_NPC_4_SPAWN_EGG.get());
                        output.accept(ModItems.TOWN_NPC_5_SPAWN_EGG.get());
                        output.accept(ModItems.TOWN_NPC_6_SPAWN_EGG.get());
                        output.accept(ModItems.ZOMBIE_NPC_SPAWN_EGG.get());
                        output.accept(ModItems.CHOSO_PLUSH.get());
                        output.accept(ModItems.YARN.get());
                        output.accept(ModItems.COPPER_COIN.get());
                        output.accept(ModItems.SILVER_COIN.get());
                        output.accept(ModItems.GOLD_COIN.get());
                        output.accept(ModItems.PLATINUM_COIN.get());
                        output.accept(ModItems.DRAGON_COIN.get());
                        output.accept(ModItems.LETTER_PAPER.get());
                        output.accept(ModItems.ADDRESSED_LETTER.get());
                        output.accept(ModItems.SEALED_LETTER.get());
                        output.accept(ModItems.OPENED_LETTER.get());
                        output.accept(ModItems.DROP_BOX.get());
                        output.accept(ModItems.LETTER_BOX.get());
                        output.accept(ModItems.TOWN_REGISTER.get());
                        output.accept(ModItems.GUILD_MARKER.get());
                        output.accept(ModItems.SPECIAL_NPC_REMOVAL_STICK.get());
                        if (parameters.hasPermissions()) {
                            output.accept(ModItems.ISLAND_RIFT.get());
                            output.accept(ModItems.RIFT_DEPARTURE_LEDGER.get());
                        }
                        // Retired ordinary housing, work and guard-post items remain
                        // registered for existing saves but are intentionally hidden.
                        section(output, "cyberraces", Items.LIME_STAINED_GLASS_PANE,
                                "CyberRaces - Appearance", ChatFormatting.GREEN, "appearance_mirror");
                        section(output, "cyberclasses", Items.PURPLE_STAINED_GLASS_PANE,
                                "CyberClasses - Class books", ChatFormatting.LIGHT_PURPLE,
                                "common_class_book", "uncommon_class_book", "rare_class_book", "legendary_class_book");
                        section(output, "cyberquest", Items.LIGHT_BLUE_STAINED_GLASS_PANE,
                                "CyberQuest - Guild & quests", ChatFormatting.AQUA,
                                "guild_board", "guild_card", "guild_contract");
                    }).build());

    private static void divider(CreativeModeTab.Output output, Item icon,
                                String title, ChatFormatting color) {
        // Vanilla creative inventories are item grids, not text lists. Named
        // glass panes mark section starts, without introducing new item IDs.
        ItemStack label = new ItemStack(icon);
        label.setHoverName(Component.literal(title).withStyle(color));
        output.accept(label, CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
    }

    private static void section(CreativeModeTab.Output output, String namespace,
                                Item icon, String title, ChatFormatting color, String... paths) {
        boolean started = false;
        for (String path : paths) {
            ResourceLocation id = new ResourceLocation(namespace, path);
            if (!ForgeRegistries.ITEMS.containsKey(id)) continue;
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (item == null || item == Items.AIR) continue;
            if (!started) {
                divider(output, icon, title, color);
                started = true;
            }
            output.accept(item);
        }
    }

    private ModCreativeTabs() {}
}
