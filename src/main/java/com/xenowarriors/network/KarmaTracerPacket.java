package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> a player whose Karma is being sensed: who's sensing it (their silhouette shows through walls for a while). */
public record KarmaTracerPacket(int id, int duration) {
    public static void encode(KarmaTracerPacket m, FriendlyByteBuf buf) { buf.writeVarInt(m.id); buf.writeVarInt(m.duration); }

    public static KarmaTracerPacket decode(FriendlyByteBuf buf) { return new KarmaTracerPacket(buf.readVarInt(), buf.readVarInt()); }

    public static void handle(KarmaTracerPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.KarmaSense.tracer(m.id, m.duration));
    }
}
