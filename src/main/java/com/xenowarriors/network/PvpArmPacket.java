package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> player: a player arm wrestle as it stands - bar 0 (their arm down: you win) .. 1; outcome -1 on, 1 you won, 0 you lost; countdown ticks to GO. */
public record PvpArmPacket(int id, String opponent, float bar, int outcome, int countdown) {
    public static void encode(PvpArmPacket m, FriendlyByteBuf b) { b.writeVarInt(m.id); b.writeUtf(m.opponent, 64); b.writeFloat(m.bar); b.writeVarInt(m.outcome + 1); b.writeVarInt(m.countdown); }
    public static PvpArmPacket decode(FriendlyByteBuf b) { return new PvpArmPacket(b.readVarInt(), b.readUtf(64), b.readFloat(), b.readVarInt() - 1, b.readVarInt()); }
    public static void handle(PvpArmPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.party.PvpScreens.arm(m));
        ctx.get().setPacketHandled(true);
    }
}
