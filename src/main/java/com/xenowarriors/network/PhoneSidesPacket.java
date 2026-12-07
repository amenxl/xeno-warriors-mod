package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> client: the phone's Side Missions app (every side mission, whose, where it stands, done once) - shown when it arrives. */
public record PhoneSidesPacket(List<Entry> entries, String current) {
    /** status: 0 ready, 1 waiting (wait ticks), 2 not met yet. */
    public record Entry(String ch, String title, String name, int status, int waitTicks, boolean done, String what) {}

    public static volatile PhoneSidesPacket CLIENT = new PhoneSidesPacket(List.of(), "");

    public static void encode(PhoneSidesPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.entries.size());
        for (Entry e : m.entries) {
            b.writeUtf(e.ch); b.writeUtf(e.title); b.writeUtf(e.name); b.writeVarInt(e.status); b.writeVarInt(e.waitTicks); b.writeBoolean(e.done); b.writeUtf(e.what);
        }
        b.writeUtf(m.current);
    }

    public static PhoneSidesPacket decode(FriendlyByteBuf b) {
        int n = b.readVarInt();
        List<Entry> l = new ArrayList<>();
        for (int i = 0; i < n; i++) l.add(new Entry(b.readUtf(), b.readUtf(), b.readUtf(), b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readUtf()));
        return new PhoneSidesPacket(l, b.readUtf());
    }

    public static void handle(PhoneSidesPacket m, Supplier<NetworkEvent.Context> ctx) {
        CLIENT = m;
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> com.xenowarriors.client.PhoneScreen.showSides(m));
    }
}
