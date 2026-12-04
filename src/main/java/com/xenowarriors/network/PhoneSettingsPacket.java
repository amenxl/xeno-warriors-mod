package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** The phone's settings. Client -> server: set setting {@code key} to {@code values[0]}. Server -> client (key -1): all of them. */
public record PhoneSettingsPacket(int key, int[] values) {
    public static void encode(PhoneSettingsPacket m, FriendlyByteBuf b) { b.writeVarInt(m.key + 1); b.writeVarIntArray(m.values); }
    public static PhoneSettingsPacket decode(FriendlyByteBuf b) { return new PhoneSettingsPacket(b.readVarInt() - 1, b.readVarIntArray(32)); }

    public static void handle(PhoneSettingsPacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) { if (m.key >= 0 && m.values.length > 0) com.xenowarriors.item.PhoneSettings.set(p, m.key, m.values[0]); }
        else for (int i = 0; i < Math.min(m.values.length, com.xenowarriors.item.PhoneSettings.CLIENT.length); i++) com.xenowarriors.item.PhoneSettings.CLIENT[i] = m.values[i];
        ctx.get().setPacketHandled(true);
    }
}
