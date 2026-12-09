package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> player, a Kamatsu Norio fight: who's dancing together (in turn order) - from now on the turns go round all of them ({@code idx}: whose turns are yours). */
public record RhythmTeamPacket(int id, List<String> names, int idx, int size) {
    public static void encode(RhythmTeamPacket m, FriendlyByteBuf b) {
        b.writeInt(m.id);
        int n = Math.min(8, m.names.size());
        b.writeVarInt(n);
        for (int i = 0; i < n; i++) b.writeUtf(m.names.get(i), 64);
        b.writeVarInt(m.idx); b.writeVarInt(m.size);
    }
    public static RhythmTeamPacket decode(FriendlyByteBuf b) {
        int id = b.readInt();
        int n = Math.min(8, b.readVarInt());
        List<String> names = new ArrayList<>();
        for (int i = 0; i < n; i++) names.add(b.readUtf(64));
        return new RhythmTeamPacket(id, names, b.readVarInt(), b.readVarInt());
    }
    public static void handle(RhythmTeamPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.rhythm.RhythmScreen.team(m.id, m.names, m.idx, m.size));
        ctx.get().setPacketHandled(true);
    }
}
