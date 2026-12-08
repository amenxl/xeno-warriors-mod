package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Player -> server: a click at the front desk - kind 0 a table, 1 the pass, 2 drop what you carry, -1 quit. */
public record DeskActionPacket(int kind, int index) {
    public static void encode(DeskActionPacket m, FriendlyByteBuf b) { b.writeVarInt(m.kind + 1); b.writeVarInt(m.index + 1); }
    public static DeskActionPacket decode(FriendlyByteBuf b) { return new DeskActionPacket(b.readVarInt() - 1, b.readVarInt() - 1); }
    public static void handle(DeskActionPacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) com.xenowarriors.story.FrontDesk.act(p, m.kind, m.index);
        ctx.get().setPacketHandled(true);
    }
}
