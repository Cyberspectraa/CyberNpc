package com.cyberspectraa.cybernpc.block;

import com.cyberspectraa.cybernpc.ward.SpawnWardData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class SpawnWardBlock extends Block implements GameMasterBlock {
    public SpawnWardBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (context.getLevel() instanceof ServerLevel level) {
            Player player = context.getPlayer();
            if (player == null || !player.canUseGameMasterBlocks()) return null;
            SpawnWardData data = SpawnWardData.get(level);
            if (!data.canAdd(context.getClickedPos())) {
                if (data.second() != null) {
                    player.displayClientMessage(Component.literal("A ward is already active. Break one corner to move it."), false);
                    describe(player, data.first(), data.second());
                } else {
                    player.displayClientMessage(Component.literal("Choose a different column for the opposite corner."), true);
                }
                return null;
            }
        }
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level instanceof ServerLevel server && placer instanceof Player player) {
            // Forge may defer onPlace until the item-use snapshot has been accepted.
            SpawnWardData data = SpawnWardData.get(server);
            BlockPos other = pos.equals(data.first()) ? data.second() : data.first();
            describe(player, other, pos);
        }
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!old.is(this) && level instanceof ServerLevel server && !SpawnWardData.get(server).add(pos)) {
            // A command or a structure can bypass the item placement check.
            server.removeBlock(pos, false);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && level instanceof ServerLevel server) SpawnWardData.get(server).remove(pos);
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!player.canUseGameMasterBlocks()) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            SpawnWardData data = SpawnWardData.get(server);
            describe(player, data.first(), data.second());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void describe(Player player, BlockPos a, BlockPos b) {
        if (a == null || b == null) {
            player.displayClientMessage(Component.literal("First ward corner set. Place the opposite corner at any height."), true);
        } else {
            player.displayClientMessage(Component.literal("Spawn Ward • " + a.toShortString() + " ↔ "
                    + b.toShortString() + " • full height"), false);
        }
    }
}
