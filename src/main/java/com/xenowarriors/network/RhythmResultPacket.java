package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Player -> server: how their rhythm game went (game.Rhythm). */
public record RhythmResultPacket(int id, boolean won, int score, int accuracy, boolean quit) {
    public static void encode(RhythmResultPacket m, FriendlyByteBuf b) { b.writeInt(m.id); b.writeBoolean(m.won); b.writeVarInt(Math.max(0, m.score)); b.writeVarInt(Math.max(0, m.accuracy)); b.writeBoolean(m.quit); }
    public static RhythmResultPacket decode(FriendlyByteBuf b) { return new RhythmResultPacket(b.readInt(), b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readBoolean()); }
    public static void handle(RhythmResultPacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) com.xenowarriors.game.Rhythm.result(p, m.id, m.won, m.score, m.accuracy, m.quit);
        ctx.get().setPacketHandled(true);
    }
}
