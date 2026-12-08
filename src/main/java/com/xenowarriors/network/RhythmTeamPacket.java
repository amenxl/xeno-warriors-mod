package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> player, a Kamatsu Norio fight: someone's joined you back to back - from now on you take turns ({@code idx}: whose turns are yours). */
public record RhythmTeamPacket(int id, String partner, String partnerChar, int idx) {
    public static void encode(RhythmTeamPacket m, FriendlyByteBuf b) { b.writeInt(m.id); b.writeUtf(m.partner, 64); b.writeUtf(m.partnerChar, 64); b.writeVarInt(m.idx); }
    public static RhythmTeamPacket decode(FriendlyByteBuf b) { return new RhythmTeamPacket(b.readInt(), b.readUtf(64), b.readUtf(64), b.readVarInt()); }
    public static void handle(RhythmTeamPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.rhythm.RhythmScreen.team(m.id, m.partner, m.idx));
        ctx.get().setPacketHandled(true);
    }
}
