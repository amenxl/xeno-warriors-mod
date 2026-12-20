package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Server -> client: how much damage your skills really did (skill id -> last, average, best, uses). */
public record SkillDamagePacket(Map<String, float[]> data) {
    public static void encode(SkillDamagePacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.data.size());
        m.data.forEach((k, v) -> { buf.writeUtf(k, 128); for (int i = 0; i < 5; i++) buf.writeFloat(i < v.length ? v[i] : 0F); });
    }

    public static SkillDamagePacket decode(FriendlyByteBuf buf) {
        int n = Math.min(4096, buf.readVarInt());
        Map<String, float[]> m = new HashMap<>();
        for (int i = 0; i < n; i++) { String k = buf.readUtf(128); m.put(k, new float[]{buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()}); }
        return new SkillDamagePacket(m);
    }

    public static void handle(SkillDamagePacket m, Supplier<NetworkEvent.Context> ctx) {
        com.xenowarriors.skill.SkillDamage.CLIENT.clear();
        com.xenowarriors.skill.SkillDamage.CLIENT.putAll(m.data);
        ctx.get().setPacketHandled(true);
    }
}
