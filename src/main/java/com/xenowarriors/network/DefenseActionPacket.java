package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: from the Defense menu - open (its state), start a level (0 = Infinite), upgrade the crystal, change its look, leave. */
public record DefenseActionPacket(int action, int arg) {
    public static final int OPEN = 0, START = 1, UPGRADE = 2, LOOK = 3, LEAVE = 4;
    public static void encode(DefenseActionPacket m, FriendlyByteBuf b) { b.writeVarInt(m.action); b.writeVarInt(m.arg); }
    public static DefenseActionPacket decode(FriendlyByteBuf b) { return new DefenseActionPacket(b.readVarInt(), b.readVarInt()); }
    public static void handle(DefenseActionPacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        ctx.get().setPacketHandled(true);
        if (p == null) return;
        switch (m.action) {
            case START -> com.xenowarriors.defense.Defense.start(p, m.arg);
            case UPGRADE -> com.xenowarriors.defense.Defense.upgrade(p);
            case LOOK -> com.xenowarriors.defense.Defense.cycleLook(p);
            case LEAVE -> com.xenowarriors.defense.Defense.leave(p, "You left Defense mode.");
            default -> {}
        }
        if (m.action != START && m.action != LEAVE) com.xenowarriors.defense.Defense.sendState(p);
    }
}
