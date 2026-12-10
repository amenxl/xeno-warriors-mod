package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Player -> server: they clicked a title card away - how long the cards on their screen still have (ticks). */
public record TitleCardSkipPacket(int left) {
    public static void encode(TitleCardSkipPacket m, FriendlyByteBuf b) { b.writeVarInt(Math.max(0, m.left)); }
    public static TitleCardSkipPacket decode(FriendlyByteBuf b) { return new TitleCardSkipPacket(b.readVarInt()); }
    public static void handle(TitleCardSkipPacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) com.xenowarriors.story.StoryCards.skipped(p, m.left);
        ctx.get().setPacketHandled(true);
    }
}
