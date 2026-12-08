package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> player: the bases near them (their chest's spot, and whether it's theirs) - home.HomeBases, for the rings. */
public record BasesPacket(List<long[]> bases) {
    public static void encode(BasesPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.bases.size());
        for (long[] x : m.bases) { b.writeLong(x[0]); b.writeBoolean(x[1] != 0); }
    }
    public static BasesPacket decode(FriendlyByteBuf b) {
        int n = Math.min(64, b.readVarInt());
        List<long[]> l = new ArrayList<>();
        for (int i = 0; i < n; i++) l.add(new long[]{b.readLong(), b.readBoolean() ? 1 : 0});
        return new BasesPacket(l);
    }
    public static void handle(BasesPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.xenowarriors.client.home.BaseRingClient.set(m.bases())));
        ctx.get().setPacketHandled(true);
    }
}
