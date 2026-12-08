package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> player: show this title card (story.StoryCards). */
public record TitleCardPacket(String card) {
    public static void encode(TitleCardPacket m, FriendlyByteBuf b) { b.writeUtf(m.card, 40); }
    public static TitleCardPacket decode(FriendlyByteBuf b) { return new TitleCardPacket(b.readUtf(40)); }
    public static void handle(TitleCardPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.xenowarriors.client.story.TitleCardOverlay.queue(m.card())));
        ctx.get().setPacketHandled(true);
    }
}
