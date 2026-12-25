package com.xenowarriors.network;

import com.xenowarriors.ka.Element;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server -> everyone near: one of the solid, glowing shapes the elements and ultimates are drawn with
 * (client.ElementFx has the kinds). element: its ordinal, -1 for none (the colour alone); entity: who it follows (-1:
 * nobody); a, b: where, and where to (or which way); size: blocks; life: ticks; ids: who a Dragon goes through.
 */
public record ElementFxPacket(int kind, int element, int color, int entity, Vec3 a, Vec3 b, float size, int life, int[] ids) {
    public static final int METEOR = 0, BLAST = 1, NOVA = 2, ERUPT = 3, DOME = 4, DRAGON = 5, AVATAR = 6, GATHER = 7, PILLAR = 8, SLASH = 9, BEAM = 10, CIRCLE = 11, SPIKES = 12;
    private static final int[] NONE = {};
    private static final double RANGE = 96;

    public static void encode(ElementFxPacket m, FriendlyByteBuf b) {
        b.writeByte(m.kind); b.writeByte(m.element); b.writeInt(m.color); b.writeVarInt(m.entity + 1);
        for (Vec3 v : new Vec3[]{m.a, m.b}) { b.writeDouble(v.x); b.writeDouble(v.y); b.writeDouble(v.z); }
        b.writeFloat(m.size); b.writeVarInt(m.life); b.writeVarIntArray(m.ids);
    }

    public static ElementFxPacket decode(FriendlyByteBuf b) {
        return new ElementFxPacket(b.readByte(), b.readByte(), b.readInt(), b.readVarInt() - 1, new Vec3(b.readDouble(), b.readDouble(), b.readDouble()),
                new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), b.readFloat(), b.readVarInt(), b.readVarIntArray(32));
    }

    public static void handle(ElementFxPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.ElementFx.receive(m));
        ctx.get().setPacketHandled(true);
    }

    public static void send(ServerLevel l, ElementFxPacket m) {
        for (ServerPlayer p : l.players()) if (p.position().distanceToSqr(m.a) < RANGE * RANGE) ModNetwork.sendToPlayer(m, p);
    }

    /** At a spot. */
    public static void at(ServerLevel l, int kind, Element el, Vec3 a, float size, int life) { send(l, new ElementFxPacket(kind, el.ordinal(), el.color, -1, a, Vec3.ZERO, size, life, NONE)); }
    /** From one spot to another (or b: a direction). */
    public static void to(ServerLevel l, int kind, Element el, Vec3 a, Vec3 b, float size, int life) { send(l, new ElementFxPacket(kind, el.ordinal(), el.color, -1, a, b, size, life, NONE)); }
    /** On someone, following them. */
    public static void on(ServerLevel l, int kind, Element el, Entity e, float size, int life) { send(l, new ElementFxPacket(kind, el.ordinal(), el.color, e.getId(), e.position(), Vec3.ZERO, size, life, NONE)); }
    /** In a plain colour (a character's). */
    public static void coloured(ServerLevel l, int kind, int color, Entity e, Vec3 a, Vec3 b, float size, int life) { send(l, new ElementFxPacket(kind, -1, color, e == null ? -1 : e.getId(), a, b, size, life, NONE)); }
}
