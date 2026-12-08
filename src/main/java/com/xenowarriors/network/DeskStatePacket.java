package com.xenowarriors.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> player: the front desk shift (story.FrontDesk): its state, "over" with the results, or empty (closed). */
public record DeskStatePacket(CompoundTag tag) {
    public static void encode(DeskStatePacket m, FriendlyByteBuf b) { b.writeNbt(m.tag); }
    public static DeskStatePacket decode(FriendlyByteBuf b) { CompoundTag t = b.readNbt(); return new DeskStatePacket(t == null ? new CompoundTag() : t); }
    public static void handle(DeskStatePacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.xenowarriors.client.desk.FrontDeskScreen.received(m.tag)));
        ctx.get().setPacketHandled(true);
    }
}
