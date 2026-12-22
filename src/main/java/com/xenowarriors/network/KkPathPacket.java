package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Kingdom Keys path, once per character: server -> client "this character got this path; keep it or pick?"; client -> server the pick. */
public record KkPathPacket(String who, String chosen, String given) {
    public static void encode(KkPathPacket m, FriendlyByteBuf b) { b.writeUtf(m.who, 64); b.writeUtf(m.chosen, 16); b.writeUtf(m.given, 16); }
    public static KkPathPacket decode(FriendlyByteBuf b) { return new KkPathPacket(b.readUtf(64), b.readUtf(16), b.readUtf(16)); }
    public static void handle(KkPathPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().setPacketHandled(true);
        var p = ctx.get().getSender();
        if (p != null) com.xenowarriors.compat.kk.KkPaths.picked(p, m.chosen, m.given);
        else DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.compat.kk.KkPathScreen.open(m.who, m.chosen, m.given));
    }
}
