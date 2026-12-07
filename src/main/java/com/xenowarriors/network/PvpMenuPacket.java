package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> player: you right-clicked another player at a party - pick a game to ask them (game.PvpGames). */
public record PvpMenuPacket(int targetId, String name) {
    public static void encode(PvpMenuPacket m, FriendlyByteBuf b) { b.writeVarInt(m.targetId); b.writeUtf(m.name, 64); }
    public static PvpMenuPacket decode(FriendlyByteBuf b) { return new PvpMenuPacket(b.readVarInt(), b.readUtf(64)); }
    public static void handle(PvpMenuPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> net.minecraft.client.Minecraft.getInstance().setScreen(new com.xenowarriors.client.party.PvpScreens.Menu(m.targetId(), m.name())));
        ctx.get().setPacketHandled(true);
    }
}
