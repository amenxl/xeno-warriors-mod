package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server from the Requests app: 0 = open it, 1 = give (fulfill) this request, 2 = decline it, 3 = hand it to a bot you're close to. */
public record RequestActionPacket(int action, String key) {
    public static void encode(RequestActionPacket m, FriendlyByteBuf b) { b.writeVarInt(m.action); b.writeUtf(m.key, 64); }
    public static RequestActionPacket decode(FriendlyByteBuf b) { return new RequestActionPacket(b.readVarInt(), b.readUtf(64)); }

    public static void handle(RequestActionPacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) switch (m.action) {
            case 0 -> com.xenowarriors.bot.BotItemRequests.open(p);
            case 1 -> { if (m.key.startsWith(com.xenowarriors.faction.FactionRequests.PREFIX)) { com.xenowarriors.faction.FactionRequests.give(p, m.key); com.xenowarriors.bot.BotItemRequests.open(p); }
                        else com.xenowarriors.bot.BotItemRequests.fulfill(p, m.key); }
            case 3 -> com.xenowarriors.bot.BotItemRequests.handOff(p, m.key);
            case 2 -> { if (m.key.startsWith(com.xenowarriors.faction.FactionRequests.PREFIX)) { com.xenowarriors.faction.FactionRequests.decline(p, m.key); com.xenowarriors.bot.BotItemRequests.open(p); }
                        else com.xenowarriors.bot.BotItemRequests.decline(p, m.key); }
            default -> {}
        }
        ctx.get().setPacketHandled(true);
    }
}
