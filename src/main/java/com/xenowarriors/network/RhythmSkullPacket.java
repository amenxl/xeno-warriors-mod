package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> player, a Kamatsu Norio fight only: you were attacked - a skull note comes up in game {@code id}; don't hit it. */
public record RhythmSkullPacket(int id) {
    public static void encode(RhythmSkullPacket m, FriendlyByteBuf b) { b.writeInt(m.id); }
    public static RhythmSkullPacket decode(FriendlyByteBuf b) { return new RhythmSkullPacket(b.readInt()); }
    public static void handle(RhythmSkullPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.rhythm.RhythmScreen.skull(m.id));
        ctx.get().setPacketHandled(true);
    }
}
