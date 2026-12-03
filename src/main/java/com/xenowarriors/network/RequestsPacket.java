package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> player: the phone's Requests app (bots' requests; minutes >= 0 = that one's waiting before asking again). */
public record RequestsPacket(List<Entry> entries) {
    public record Entry(String key, String type, String name, ItemStack item, int n, int tier, int have, int minutes) {}

    public static void encode(RequestsPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.entries.size());
        for (Entry e : m.entries) {
            b.writeUtf(e.key, 64); b.writeUtf(e.type, 32); b.writeUtf(e.name, 100); b.writeItem(e.item);
            b.writeVarInt(e.n); b.writeVarInt(e.tier); b.writeVarInt(e.have); b.writeInt(e.minutes);
        }
    }

    public static RequestsPacket decode(FriendlyByteBuf b) {
        int n = Math.min(64, b.readVarInt());
        List<Entry> l = new ArrayList<>();
        for (int i = 0; i < n; i++) l.add(new Entry(b.readUtf(64), b.readUtf(32), b.readUtf(100), b.readItem(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readInt()));
        return new RequestsPacket(l);
    }

    public static void handle(RequestsPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.PhoneScreen.showRequests(m));
        ctx.get().setPacketHandled(true);
    }
}
