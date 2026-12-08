package com.xenowarriors.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> player: a phone app's state ("garage", "delivery") - kept on the client for the app to draw. */
public record PhoneDataPacket(String app, CompoundTag tag) {
    /** The local player's, by app (on the client). */
    public static final java.util.Map<String, CompoundTag> CLIENT = new java.util.HashMap<>();

    public static CompoundTag client(String app) { return CLIENT.getOrDefault(app, new CompoundTag()); }

    public static void encode(PhoneDataPacket m, FriendlyByteBuf b) { b.writeUtf(m.app, 40); b.writeNbt(m.tag); }
    public static PhoneDataPacket decode(FriendlyByteBuf b) { String a = b.readUtf(40); CompoundTag t = b.readNbt(); return new PhoneDataPacket(a, t == null ? new CompoundTag() : t); }
    public static void handle(PhoneDataPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> {
            CLIENT.put(m.app, m.tag);
            com.xenowarriors.client.PhoneScreen.kfUpdated();                       // (redraws whichever app is open)
        }));
        ctx.get().setPacketHandled(true);
    }
}
