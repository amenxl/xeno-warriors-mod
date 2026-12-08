package com.xenowarriors.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> player: the KF (Kusini's Farm) app's state - your delivery, an offer waiting, when you can ask again. */
public record KfStatePacket(CompoundTag tag) {
    /** The local player's (on the client). */
    public static CompoundTag CLIENT = new CompoundTag();
    public static void encode(KfStatePacket m, FriendlyByteBuf b) { b.writeNbt(m.tag); }
    public static KfStatePacket decode(FriendlyByteBuf b) { CompoundTag t = b.readNbt(); return new KfStatePacket(t == null ? new CompoundTag() : t); }
    public static void handle(KfStatePacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> {
            CLIENT = m.tag;
            com.xenowarriors.client.PhoneScreen.kfUpdated();                       // (a client class's own method: a dedicated server never loads it)
        }));
        ctx.get().setPacketHandled(true);
    }
}
