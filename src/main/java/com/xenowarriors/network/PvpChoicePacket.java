package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Player -> server: the game picked for that player (1 arm wrestle, 2 rap battle, 3 dance-off), or a push in a player arm wrestle (kind 0: target = the game's id). */
public record PvpChoicePacket(int targetId, int kind) {
    public static void encode(PvpChoicePacket m, FriendlyByteBuf b) { b.writeVarInt(m.targetId); b.writeVarInt(m.kind); }
    public static PvpChoicePacket decode(FriendlyByteBuf b) { return new PvpChoicePacket(b.readVarInt(), b.readVarInt()); }
    public static void handle(PvpChoicePacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) {
            if (m.kind() == 0) com.xenowarriors.game.PvpGames.push(p, m.targetId());
            else com.xenowarriors.game.PvpGames.choose(p, m.targetId(), m.kind());
        }
        ctx.get().setPacketHandled(true);
    }
}
