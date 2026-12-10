package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> player: a story mission's starting - its loading screen (client.story.MissionLoadingScreen). */
public record MissionLoadPacket(String mission, String line) {
    public static void encode(MissionLoadPacket m, FriendlyByteBuf b) { b.writeUtf(m.mission, 128); b.writeUtf(m.line, 128); }
    public static MissionLoadPacket decode(FriendlyByteBuf b) { return new MissionLoadPacket(b.readUtf(128), b.readUtf(128)); }
    public static void handle(MissionLoadPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.xenowarriors.client.story.MissionLoadingScreen.start(m.mission(), m.line())));
        ctx.get().setPacketHandled(true);
    }
}
