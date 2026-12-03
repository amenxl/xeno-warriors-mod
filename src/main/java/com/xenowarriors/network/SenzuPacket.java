package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> everyone watching: this player or bot is eating a Senzu Bean (the bite, then the jump up). */
public record SenzuPacket(int id) {
    public static void encode(SenzuPacket m, FriendlyByteBuf buf) { buf.writeVarInt(m.id); }
    public static SenzuPacket decode(FriendlyByteBuf buf) { return new SenzuPacket(buf.readVarInt()); }

    public static void handle(SenzuPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.SenzuClient.start(m.id));
        ctx.get().setPacketHandled(true);
    }
}
