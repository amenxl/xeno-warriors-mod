package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Player -> server, a fighting rhythm game only (Kamatsu Norio): each of your notes as it's judged - 0 miss, 1 bad, 2 good, 3 sick; a skull note: 4 hit (you take the attack), 5 dodged. */
public record RhythmNotePacket(int id, int kind) {
    public static void encode(RhythmNotePacket m, FriendlyByteBuf b) { b.writeInt(m.id); b.writeVarInt(m.kind); }
    public static RhythmNotePacket decode(FriendlyByteBuf b) { return new RhythmNotePacket(b.readInt(), b.readVarInt()); }
    public static void handle(RhythmNotePacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) com.xenowarriors.game.Rhythm.note(p, m.id, m.kind);
        ctx.get().setPacketHandled(true);
    }
}
