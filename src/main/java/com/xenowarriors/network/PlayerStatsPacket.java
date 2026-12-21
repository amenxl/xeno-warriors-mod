package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

/** Server -> client: every online player's character, level and stats. */
public record PlayerStatsPacket(List<Entry> players, Me me) {
    public record Entry(String name, String type, int level, int speed, int attack, int defense, float karma,
                        float health, float maxHealth, boolean self, boolean party, long karmaLevel) {}

    /** Extra detail about yourself for the "My Warrior" tab. */
    public record Me(float speedXp, float attackXp, float defenseXp, int senseRange, int senseSeconds, int senseUses,
                     int sealed, boolean inRealm, boolean prisoner, int pets, int flightMinutes, int mining, float miningXp,
                     int bladeLevel, float bladeXp, int realmLeft, int realmMax, int cooldownLeft,
                     int craft, float craftXp, int smelt, float smeltXp, int appetite, float appetiteXp,
                     int building, float buildingXp,
                     /** A made character's bonds with the characters whose idles it can borrow (YouIdles.OWNERS order). */
                     int[] idleBonds,
                     /** Karma Damage (stats/KarmaPower) and its progress; Element Damage from Element Crystals: "Fire +20% (10 crystals)" lines, empty for a show character */
                     int karmaPower, float karmaPowerXp, String elementDamage,
                     /** Other mods' levels: "label|value|label|value..." (Kingdom Keys' level and stats, DragonMineZ's share of the Karma Level); empty: none */
                     String modLevels) {}

    public static void encode(PlayerStatsPacket m, FriendlyByteBuf buf) {
        buf.writeCollection(m.players, (b, e) -> {
            b.writeUtf(e.name());
            b.writeUtf(e.type());
            b.writeVarInt(e.level());
            b.writeVarInt(e.speed());
            b.writeVarInt(e.attack());
            b.writeVarInt(e.defense());
            b.writeFloat(e.karma());
            b.writeFloat(e.health());
            b.writeFloat(e.maxHealth());
            b.writeBoolean(e.self());
            b.writeBoolean(e.party());
            b.writeVarLong(e.karmaLevel());
        });
        Me me = m.me;
        buf.writeFloat(me.speedXp());
        buf.writeFloat(me.attackXp());
        buf.writeFloat(me.defenseXp());
        buf.writeVarInt(me.senseRange());
        buf.writeVarInt(me.senseSeconds());
        buf.writeVarInt(me.senseUses());
        buf.writeVarInt(me.sealed());
        buf.writeBoolean(me.inRealm());
        buf.writeBoolean(me.prisoner());
        buf.writeVarInt(me.pets());
        buf.writeVarInt(me.flightMinutes());
        buf.writeVarInt(me.mining());
        buf.writeFloat(me.miningXp());
        buf.writeVarInt(me.bladeLevel());
        buf.writeFloat(me.bladeXp());
        buf.writeVarInt(me.realmLeft());
        buf.writeVarInt(me.realmMax());
        buf.writeVarInt(me.cooldownLeft());
        buf.writeVarInt(me.craft());
        buf.writeFloat(me.craftXp());
        buf.writeVarInt(me.smelt());
        buf.writeFloat(me.smeltXp());
        buf.writeVarInt(me.appetite());
        buf.writeFloat(me.appetiteXp());
        buf.writeVarInt(me.building());
        buf.writeFloat(me.buildingXp());
        buf.writeVarIntArray(me.idleBonds());
        buf.writeVarInt(me.karmaPower());
        buf.writeFloat(me.karmaPowerXp());
        buf.writeUtf(me.elementDamage(), 256);
        buf.writeUtf(me.modLevels(), 512);
    }

    public static PlayerStatsPacket decode(FriendlyByteBuf buf) {
        List<Entry> list = buf.readList(b -> new Entry(b.readUtf(), b.readUtf(), b.readVarInt(), b.readVarInt(),
                b.readVarInt(), b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readBoolean(), b.readBoolean(), b.readVarLong()));
        Me me = new Me(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readFloat(),
                buf.readVarInt(), buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readFloat(), buf.readVarInt(), buf.readFloat(), buf.readVarInt(), buf.readFloat(),
                buf.readVarInt(), buf.readFloat(), buf.readVarIntArray(64), buf.readVarInt(), buf.readFloat(), buf.readUtf(256), buf.readUtf(512));
        return new PlayerStatsPacket(list, me);
    }

    public static void handle(PlayerStatsPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.PlayerStatsScreen.receive(m.players, m.me));
    }
}
