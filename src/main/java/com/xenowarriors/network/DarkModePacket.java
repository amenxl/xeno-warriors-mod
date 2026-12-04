package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> clients: a Mikiko's Dark mode (mikiko/DarkMode): 0 off, 1 transforming, 2 dark; and his heart rate (bpm). */
public record DarkModePacket(int entityId, int state, int bpm) {
    public static void encode(DarkModePacket m, FriendlyByteBuf buf) { buf.writeVarInt(m.entityId); buf.writeByte(m.state); buf.writeVarInt(m.bpm); }

    public static DarkModePacket decode(FriendlyByteBuf buf) { return new DarkModePacket(buf.readVarInt(), buf.readByte(), buf.readVarInt()); }

    public static void handle(DarkModePacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.mikiko.DarkModeClient.set(m.entityId, m.state, m.bpm));
    }
}
