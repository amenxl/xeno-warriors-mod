package com.xenowarriors.network;

import com.xenowarriors.collection.Achievements;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server -> player: their Collection (every hostile enemy + defeats), whether it's unlocked in the menu, Tower floor /
 * best, and the achievements (each one's title, description, how hard it is and whether you have it) with your points.
 */
public record CollectionPacket(String[] ids, int[] counts, int total, boolean show, boolean unlocked, int floor, int best,
                               List<Achievements.Entry> achievements, int achievementPoints) {
    public CollectionPacket(String[] ids, int[] counts, int total, boolean show, boolean unlocked, int floor, int best) {
        this(ids, counts, total, show, unlocked, floor, best, List.of(), 0);
    }

    public static void encode(CollectionPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.ids.length);
        for (int i = 0; i < m.ids.length; i++) { b.writeUtf(m.ids[i]); b.writeVarInt(m.counts[i]); }
        b.writeVarInt(m.total); b.writeBoolean(m.show); b.writeBoolean(m.unlocked); b.writeVarInt(m.floor); b.writeVarInt(m.best);
        int n = Math.min(4096, m.achievements.size());
        b.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            Achievements.Entry e = m.achievements.get(i);
            b.writeComponent(e.title()); b.writeComponent(e.desc()); b.writeByte(e.tier()); b.writeBoolean(e.done());
        }
        b.writeVarInt(m.achievementPoints);
    }
    public static CollectionPacket decode(FriendlyByteBuf b) {
        int n = Math.min(4096, b.readVarInt()); String[] ids = new String[n]; int[] c = new int[n];
        for (int i = 0; i < n; i++) { ids[i] = b.readUtf(); c[i] = b.readVarInt(); }
        int total = b.readVarInt(); boolean show = b.readBoolean(), unlocked = b.readBoolean(); int floor = b.readVarInt(), best = b.readVarInt();
        int an = Math.min(4096, b.readVarInt());
        List<Achievements.Entry> ach = new ArrayList<>(an);
        for (int i = 0; i < an; i++) ach.add(new Achievements.Entry(b.readComponent(), b.readComponent(), b.readByte(), b.readBoolean()));
        return new CollectionPacket(ids, c, total, show, unlocked, floor, best, ach, b.readVarInt());
    }
    public static void handle(CollectionPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.PacketScreens.openCollection(m));
        ctx.get().setPacketHandled(true);
    }
}
