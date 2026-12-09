package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server -> a player at an Uno table (game/Uno): what they see - their own hand, the top card and colour, whose turn,
 * everyone's names and card counts, the card they just drew (if it can go), the last thing that happened.
 */
public record UnoStatePacket(int id, int me, int[] hand, int top, int color, int turn, int dir, String[] names, String[] chars, int[] counts,
                             int drawn, int deck, String log, boolean over, int winner, boolean open) {
    public static void encode(UnoStatePacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.id); b.writeVarInt(m.me); b.writeVarIntArray(m.hand); b.writeInt(m.top); b.writeVarInt(m.color); b.writeVarInt(m.turn); b.writeInt(m.dir);
        b.writeVarInt(m.names.length);
        for (int i = 0; i < m.names.length; i++) { b.writeUtf(m.names[i], 64); b.writeUtf(m.chars[i], 64); b.writeVarInt(m.counts[i]); }
        b.writeInt(m.drawn); b.writeVarInt(m.deck); b.writeUtf(m.log, 512); b.writeBoolean(m.over); b.writeInt(m.winner); b.writeBoolean(m.open);
    }

    public static UnoStatePacket decode(FriendlyByteBuf b) {
        int id = b.readVarInt(), me = b.readVarInt();
        int[] hand = b.readVarIntArray(200);
        int top = b.readInt(), color = b.readVarInt(), turn = b.readVarInt(), dir = b.readInt();
        int n = Math.min(b.readVarInt(), 16);
        String[] names = new String[n], chars = new String[n];
        int[] counts = new int[n];
        for (int i = 0; i < n; i++) { names[i] = b.readUtf(64); chars[i] = b.readUtf(64); counts[i] = b.readVarInt(); }
        return new UnoStatePacket(id, me, hand, top, color, turn, dir, names, chars, counts, b.readInt(), b.readVarInt(), b.readUtf(512), b.readBoolean(), b.readInt(), b.readBoolean());
    }

    public static void handle(UnoStatePacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.party.UnoScreen.received(m));
        ctx.get().setPacketHandled(true);
    }
}
