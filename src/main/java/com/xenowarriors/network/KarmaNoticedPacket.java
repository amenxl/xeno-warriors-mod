package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> the sensing player (and party who share it): these enemies felt your Karma Sensing and are coming for you. */
public record KarmaNoticedPacket(int[] ids, int duration) {
    public static void encode(KarmaNoticedPacket m, FriendlyByteBuf buf) { buf.writeVarIntArray(m.ids); buf.writeVarInt(m.duration); }

    public static KarmaNoticedPacket decode(FriendlyByteBuf buf) { return new KarmaNoticedPacket(buf.readVarIntArray(), buf.readVarInt()); }

    public static void handle(KarmaNoticedPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.KarmaSense.noticed(m.ids, m.duration));
    }
}
