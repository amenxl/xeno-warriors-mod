package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> player: the raiders of a raid near them (entity ids) - outlined red for a few seconds (client.RaidGlow). */
public record RaidGlowPacket(int[] ids) {
    public static void encode(RaidGlowPacket m, FriendlyByteBuf b) { b.writeVarIntArray(m.ids); }
    public static RaidGlowPacket decode(FriendlyByteBuf b) { return new RaidGlowPacket(b.readVarIntArray(256)); }
    public static void handle(RaidGlowPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.xenowarriors.client.RaidGlow.mark(m.ids())));
        ctx.get().setPacketHandled(true);
    }
}
