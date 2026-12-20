package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server -> player, a Kamatsu Norio fight only: you were attacked - a skull note comes up in game {@code id}; don't hit it.
 * kind 1: a gold Karma note instead (Endless Style of Life) - hit it for Karma.
 */
public record RhythmSkullPacket(int id, int kind) {
    public RhythmSkullPacket(int id) { this(id, 0); }
    public static void encode(RhythmSkullPacket m, FriendlyByteBuf b) { b.writeInt(m.id); b.writeVarInt(m.kind); }
    public static RhythmSkullPacket decode(FriendlyByteBuf b) { return new RhythmSkullPacket(b.readInt(), b.readVarInt()); }
    public static void handle(RhythmSkullPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.rhythm.RhythmScreen.special(m.id, m.kind));
        ctx.get().setPacketHandled(true);
    }
}
