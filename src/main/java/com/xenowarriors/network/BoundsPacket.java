package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> player: the edge of the mission's place (a circle and a ceiling) to show as a wall of light; on false, none. */
public record BoundsPacket(boolean on, double cx, double cz, float radius, float floor, float ceiling, int color) {
    public static void encode(BoundsPacket m, FriendlyByteBuf b) { b.writeBoolean(m.on); b.writeDouble(m.cx); b.writeDouble(m.cz); b.writeFloat(m.radius); b.writeFloat(m.floor); b.writeFloat(m.ceiling); b.writeInt(m.color); }
    public static BoundsPacket decode(FriendlyByteBuf b) { return new BoundsPacket(b.readBoolean(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat(), b.readFloat(), b.readInt()); }
    public static void handle(BoundsPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.xenowarriors.client.story.BoundsClient.set(m)));
        ctx.get().setPacketHandled(true);
    }
}
