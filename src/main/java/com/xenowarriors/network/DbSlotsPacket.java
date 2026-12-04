package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: the Dragon Ball techniques in your skill slots (and their names). */
public record DbSlotsPacket(String[] ids, String[] names) {
    public static void encode(DbSlotsPacket m, FriendlyByteBuf buf) {
        for (int i = 0; i < com.xenowarriors.compat.DbSkills.SLOTS; i++) {
            buf.writeUtf(m.ids[i] == null ? "" : m.ids[i]);
            buf.writeUtf(m.names[i] == null ? "" : m.names[i]);
        }
    }

    public static DbSlotsPacket decode(FriendlyByteBuf buf) {
        String[] ids = new String[com.xenowarriors.compat.DbSkills.SLOTS], names = new String[ids.length];
        for (int i = 0; i < ids.length; i++) {
            String a = buf.readUtf(), b = buf.readUtf();
            ids[i] = a.isEmpty() ? null : a; names[i] = b.isEmpty() ? null : b;
        }
        return new DbSlotsPacket(ids, names);
    }

    public static void handle(DbSlotsPacket m, Supplier<NetworkEvent.Context> ctx) {
        System.arraycopy(m.ids, 0, com.xenowarriors.compat.DbSkills.CLIENT, 0, m.ids.length);
        System.arraycopy(m.names, 0, com.xenowarriors.compat.DbSkills.CLIENT_NAMES, 0, m.names.length);
        ctx.get().setPacketHandled(true);
    }
}
