package com.cyberspectraa.cybernpc.command;

import com.cyberspectraa.cybernpc.town.TownLandmarks;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;

public final class TownLandmarkCommands {
    private static final String SELECTION = "CyberNpcAreaSelection";
    private TownLandmarkCommands() {}

    public static void register(RegisterCommandsEvent event) {
        var area = Commands.literal("area")
                .then(Commands.literal("start").executes(ctx -> start(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("mark").then(Commands.argument("id", StringArgumentType.word())
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(ctx -> add(ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "id"),
                                        StringArgumentType.getString(ctx, "name"), false)))))
                .then(Commands.literal("finish").then(Commands.argument("id", StringArgumentType.word())
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(ctx -> add(ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "id"),
                                        StringArgumentType.getString(ctx, "name"), true)))))
                .then(Commands.literal("cancel").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    player.getPersistentData().remove(SELECTION);
                    player.sendSystemMessage(Component.literal("Area selection cleared."));
                    return 1;
                }))
                .then(Commands.literal("list").executes(ctx -> list(ctx.getSource())))
                .then(Commands.literal("remove").then(Commands.argument("id", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (var place : TownLandmarks.get(ctx.getSource().getLevel()).all())
                                if (place.id().startsWith(builder.getRemainingLowerCase())) builder.suggest(place.id());
                            return builder.buildFuture();
                        })
                        .executes(ctx -> {
                            String id = StringArgumentType.getString(ctx, "id");
                            if (!TownLandmarks.get(ctx.getSource().getLevel()).remove(id)) {
                                ctx.getSource().sendFailure(Component.literal("No registered place with ID " + id));
                                return 0;
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal("Removed place " + id), false);
                            return 1;
                        })));
        event.getDispatcher().register(Commands.literal("cadmin")
                .requires(source -> source.hasPermission(2)).then(area));
    }

    private static int start(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Dimension", player.serverLevel().dimension().location().toString());
        tag.putLong("Position", player.blockPosition().asLong());
        player.getPersistentData().put(SELECTION, tag);
        player.sendSystemMessage(Component.literal("First corner saved. Walk to the opposite corner and use /cadmin area finish <id> <name>."));
        return 1;
    }

    private static int add(ServerPlayer player, String id, String name, boolean region) {
        BlockPos end = player.blockPosition(), start = end;
        if (region) {
            CompoundTag tag = player.getPersistentData().getCompound(SELECTION);
            if (!tag.contains("Position", Tag.TAG_LONG)
                    || !tag.getString("Dimension").equals(player.serverLevel().dimension().location().toString())) {
                player.sendSystemMessage(Component.literal("Use /cadmin area start in this dimension first."));
                return 0;
            }
            start = BlockPos.of(tag.getLong("Position"));
        }
        String error = TownLandmarks.get(player.serverLevel()).add(player.serverLevel(), id, name.trim(), start, end);
        if (error != null) {
            player.sendSystemMessage(Component.literal(error));
            return 0;
        }
        if (region) player.getPersistentData().remove(SELECTION);
        player.sendSystemMessage(Component.literal("Registered " + name + " (" + id + "). Nearby town NPCs can give directions."));
        return 1;
    }

    private static int list(CommandSourceStack source) {
        var places = TownLandmarks.get(source.getLevel()).all();
        source.sendSuccess(() -> Component.literal("Registered public places: " + places.size()), false);
        for (var p : places)
            source.sendSuccess(() -> Component.literal(p.id() + ": " + p.name() + " ["
                    + p.dimension() + "] " + p.min().toShortString() + " to " + p.max().toShortString()), false);
        return places.size();
    }
}
