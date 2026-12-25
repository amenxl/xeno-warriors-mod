package com.xenowarriors.network;

import com.xenowarriors.skill.ffr.DiscoTraining;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: how many of Komatsu's lessons you've passed; open: bring the lessons up (you talked to him). */
public record DiscoTrainingPacket(int done, boolean open) {
    public static void encode(DiscoTrainingPacket m, FriendlyByteBuf b) { b.writeVarInt(m.done); b.writeBoolean(m.open); }
    public static DiscoTrainingPacket decode(FriendlyByteBuf b) { return new DiscoTrainingPacket(b.readVarInt(), b.readBoolean()); }
    public static void handle(DiscoTrainingPacket m, Supplier<NetworkEvent.Context> ctx) {
        DiscoTraining.clientDone = m.done;
        if (m.open) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.rhythm.DojoPracticeScreen.openLessons());
        ctx.get().setPacketHandled(true);
    }
}
