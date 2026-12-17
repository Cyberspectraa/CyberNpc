package com.cyberspectraa.cybernpc.item;

import com.cyberspectraa.cybernpc.mail.MailItemData;
import com.cyberspectraa.cybernpc.network.LetterReadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class AddressedLetterItem extends Item {
    public AddressedLetterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level level,
            Player player,
            InteractionHand hand
    ) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            MailItemData.Draft draft = MailItemData.readDraft(stack);
            if (draft == null) {
                player.sendSystemMessage(Component.literal(
                        "This addressed letter has no valid address."
                ));
            } else {
                if (player instanceof ServerPlayer reader)
                    LetterReadPacket.send(reader,draft.senderName(),draft.recipientName(),draft.message(),true);
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
