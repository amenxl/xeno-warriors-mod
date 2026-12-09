package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** A player at an Uno table -> server: 0 play the card at {@code idx} ({@code pick}: a wild's colour), 1 draw / keep the drawn card, 2 leave. */
public record UnoActionPacket(int id, int what, int idx, int pick) {
    public static void encode(UnoActionPacket m, FriendlyByteBuf b) { b.writeVarInt(m.id); b.writeVarInt(m.what); b.writeInt(m.idx); b.writeInt(m.pick); }
    public static UnoActionPacket decode(FriendlyByteBuf b) { return new UnoActionPacket(b.readVarInt(), b.readVarInt(), b.readInt(), b.readInt()); }
    public static void handle(UnoActionPacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) com.xenowarriors.game.Uno.action(p, m.id, m.what, m.idx, m.pick);
        ctx.get().setPacketHandled(true);
    }
}
