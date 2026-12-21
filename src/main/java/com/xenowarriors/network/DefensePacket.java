package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: your Defense mode progress (for its menu). */
public record DefensePacket(int beaten, long best, int upgrades, String look, boolean inRun, long money) {
    public static void encode(DefensePacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.beaten); b.writeVarLong(m.best); b.writeVarInt(m.upgrades); b.writeUtf(m.look, 32); b.writeBoolean(m.inRun); b.writeVarLong(m.money);
    }
    public static DefensePacket decode(FriendlyByteBuf b) {
        return new DefensePacket(b.readVarInt(), b.readVarLong(), b.readVarInt(), b.readUtf(32), b.readBoolean(), b.readVarLong());
    }
    public static void handle(DefensePacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().setPacketHandled(true);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.defense.DefenseScreen.receive(m));
    }
}
