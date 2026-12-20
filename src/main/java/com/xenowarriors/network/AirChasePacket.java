package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> server: I jumped (or took off) after the airborne enemy I'm locked on to (client/AirChase). The landing
 * after it does no fall damage - checked: the target has to be real, close, alive and up in the air.
 */
public record AirChasePacket(int targetId) {
    public static final String NO_FALL = "xw_airchase_nofall";
    /** (Tests) chases the server accepted. */
    public static int accepted;

    public static void encode(AirChasePacket m, FriendlyByteBuf b) { b.writeInt(m.targetId); }
    public static AirChasePacket decode(FriendlyByteBuf b) { return new AirChasePacket(b.readInt()); }

    public static void handle(AirChasePacket m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        ctx.get().setPacketHandled(true);
        if (p == null || !(p.level().getEntity(m.targetId) instanceof LivingEntity t) || !t.isAlive() || t.distanceToSqr(p) > 26 * 26 || t.onGround()) return;
        accepted++;
        p.getPersistentData().putLong(NO_FALL, p.level().getGameTime() + 120);
        p.fallDistance = 0;
    }

    /** The landing from a chase: no fall damage (once). */
    public static boolean noFall(ServerPlayer p) {
        long until = p.getPersistentData().getLong(NO_FALL);
        if (until <= 0) return false;
        p.getPersistentData().remove(NO_FALL);
        return p.level().getGameTime() <= until;
    }
}
