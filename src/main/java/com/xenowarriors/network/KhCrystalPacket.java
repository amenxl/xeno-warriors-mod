package com.xenowarriors.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Spell Crystals: client -> server (kind "" = just the state; a kind = set it / take it out), server -> client the state. */
public record KhCrystalPacket(String kind, CompoundTag state) {
    public static void encode(KhCrystalPacket m, FriendlyByteBuf b) { b.writeUtf(m.kind, 32); b.writeNbt(m.state == null ? new CompoundTag() : m.state); }
    public static KhCrystalPacket decode(FriendlyByteBuf b) { return new KhCrystalPacket(b.readUtf(32), b.readNbt()); }
    public static void handle(KhCrystalPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().setPacketHandled(true);
        var p = ctx.get().getSender();
        if (p != null) {                                                                   // (from the client)
            if (!m.kind.isEmpty() && java.util.Arrays.asList(com.xenowarriors.compat.kk.KhCrystals.KINDS).contains(m.kind)) com.xenowarriors.compat.kk.KhCrystals.toggle(p, m.kind);
            ModNetwork.sendToPlayer(new KhCrystalPacket("", com.xenowarriors.compat.kk.KhCrystals.state(p)), p);
        } else DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.compat.kk.KhCrystalScreen.receive(m.state));
    }
}
