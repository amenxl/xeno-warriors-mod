package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> player: a rhythm game starts (game.Rhythm); a negative id closes that game's screen. */
public record RhythmStartPacket(int id, String mode, int level, String opponent, String opponentChar, long seed) {
    /** How long a song is at each level (seconds). */
    public static int songSeconds(int level) { return 44 + level * 4; }
    /** A fighting one (Kamatsu Norio): short. */
    public static int fightSeconds(int level) { return 14 + level * 2; }

    public static void encode(RhythmStartPacket m, FriendlyByteBuf b) {
        b.writeInt(m.id); b.writeUtf(m.mode, 16); b.writeVarInt(m.level); b.writeUtf(m.opponent, 64); b.writeUtf(m.opponentChar, 32); b.writeLong(m.seed);
    }
    public static RhythmStartPacket decode(FriendlyByteBuf b) {
        return new RhythmStartPacket(b.readInt(), b.readUtf(16), b.readVarInt(), b.readUtf(64), b.readUtf(32), b.readLong());
    }
    public static void handle(RhythmStartPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.rhythm.RhythmScreen.received(m));
        ctx.get().setPacketHandled(true);
    }
}
