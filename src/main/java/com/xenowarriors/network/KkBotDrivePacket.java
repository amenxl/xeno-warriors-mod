package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> clients near a bot: it Drove into this form for so long (its outfit takes the form's colours). */
public record KkBotDrivePacket(int id, String form, int ticks) {
    public static void encode(KkBotDrivePacket m, FriendlyByteBuf b) { b.writeVarInt(m.id); b.writeUtf(m.form, 64); b.writeVarInt(m.ticks); }
    public static KkBotDrivePacket decode(FriendlyByteBuf b) { return new KkBotDrivePacket(b.readVarInt(), b.readUtf(64), b.readVarInt()); }
    public static void handle(KkBotDrivePacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().setPacketHandled(true);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.race.DriveLook.botDrove(m.id, m.form, m.ticks));
    }
}
