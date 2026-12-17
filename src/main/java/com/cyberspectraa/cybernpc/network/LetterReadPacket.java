package com.cyberspectraa.cybernpc.network;

import com.cyberspectraa.cybernpc.client.LetterReadingScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import java.util.function.Supplier;

/** Only the server sends a validated, held letter to its reader. */
public record LetterReadPacket(String sender, String recipient, String message, boolean draft) {
    public static void send(ServerPlayer player, String sender, String recipient, String message, boolean draft) {
        CyberNpcNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new LetterReadPacket(limit(sender, 64), limit(recipient, 64), limit(message, 2048), draft));
    }
    private static String limit(String s, int n) { return s.length() <= n ? s : s.substring(0,n); }
    public static void encode(LetterReadPacket p, FriendlyByteBuf buf) {
        buf.writeUtf(p.sender,64); buf.writeUtf(p.recipient,64); buf.writeUtf(p.message,2048); buf.writeBoolean(p.draft);
    }
    public static LetterReadPacket decode(FriendlyByteBuf buf) {
        return new LetterReadPacket(buf.readUtf(64),buf.readUtf(64),buf.readUtf(2048),buf.readBoolean());
    }
    public static void handle(LetterReadPacket p, Supplier<NetworkEvent.Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> LetterReadingScreen.open(p));
        supplier.get().setPacketHandled(true);
    }
}
