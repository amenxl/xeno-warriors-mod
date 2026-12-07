package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server from the shop screen: 0 = buy offer i, 1 = hand in task i (at that shopkeeper). */
public record ShopActionPacket(int shop, int action, int index) {
    public static void encode(ShopActionPacket m, FriendlyByteBuf b) { b.writeVarInt(m.shop); b.writeVarInt(m.action); b.writeVarInt(m.index); }
    public static ShopActionPacket decode(FriendlyByteBuf b) { return new ShopActionPacket(b.readVarInt(), b.readVarInt(), b.readVarInt()); }
    public static void handle(ShopActionPacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) com.xenowarriors.shop.Shopkeepers.act(p, m.shop, m.action, m.index);
        ctx.get().setPacketHandled(true);
    }
}
