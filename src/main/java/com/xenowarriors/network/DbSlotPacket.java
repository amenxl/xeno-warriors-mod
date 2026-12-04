package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> server. Action 0: put a learned Dragon Ball technique in skill slot {@code slot} ("" takes it out). Action
 * 1: that slot's key pressed (target: your lock-on, -1 none). Action 2: the key let go (a charged ki attack fires).
 */
public record DbSlotPacket(int action, int slot, String id, int target) {
    public static final int SET = 0, START = 1, RELEASE = 2;

    public static void encode(DbSlotPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.action); buf.writeVarInt(m.slot); buf.writeUtf(m.id == null ? "" : m.id, 128); buf.writeInt(m.target);
    }

    public static DbSlotPacket decode(FriendlyByteBuf buf) {
        return new DbSlotPacket(buf.readVarInt(), buf.readVarInt(), buf.readUtf(128), buf.readInt());
    }

    public static void handle(DbSlotPacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) switch (m.action) {
            case SET -> com.xenowarriors.compat.DbSkills.set(p, m.slot, m.id);
            case START -> com.xenowarriors.compat.DbSkills.start(p, m.slot, m.target);
            case RELEASE -> com.xenowarriors.compat.DbSkills.release(p);
            default -> {}
        }
        ctx.get().setPacketHandled(true);
    }
}
