package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> owner: open a bot teammate's menu (its mode, level, pets, whether it can fly you). */
public record OpenBotMenuPacket(int botId, String character, int mode, int level, boolean canFly, String[] petNames, int[] petIds, boolean radar, boolean pod, boolean blood) {
    /** (blood: you're playing a Rebringer you made - the menu offers to take their blood) */
    public OpenBotMenuPacket(int botId, String character, int mode, int level, boolean canFly, String[] petNames, int[] petIds, boolean radar, boolean pod) {
        this(botId, character, mode, level, canFly, petNames, petIds, radar, pod, false);
    }
    /** (radar: it carries a Dragon Radar - the menu offers to send it looking for the Dragon Balls) */
    public OpenBotMenuPacket(int botId, String character, int mode, int level, boolean canFly, String[] petNames, int[] petIds) {
        this(botId, character, mode, level, canFly, petNames, petIds, false, false, false);
    }
    /** (pod: it carries a Saiyan Space Pod - the menu offers to send it off to train on another planet) */
    public OpenBotMenuPacket(int botId, String character, int mode, int level, boolean canFly, String[] petNames, int[] petIds, boolean radar) {
        this(botId, character, mode, level, canFly, petNames, petIds, radar, false, false);
    }
    /** Extra rows its menu needs (a radar's button, a pod's, a Rebringer's blood button). */
    public int extraRows() { return (radar ? 1 : 0) + (pod ? 1 : 0) + (blood ? 1 : 0) + (com.xenowarriors.compat.kk.Kk.loaded() ? 1 : 0); }   // (Kingdom Keys: "Send on an errand")
    public static void encode(OpenBotMenuPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.botId); b.writeUtf(m.character); b.writeVarInt(m.mode); b.writeVarInt(m.level); b.writeBoolean(m.canFly);
        b.writeVarInt(m.petNames.length);
        for (int i = 0; i < m.petNames.length; i++) { b.writeUtf(m.petNames[i]); b.writeVarInt(m.petIds[i]); }
        b.writeBoolean(m.radar); b.writeBoolean(m.pod); b.writeBoolean(m.blood);
    }
    public static OpenBotMenuPacket decode(FriendlyByteBuf b) {
        int id = b.readVarInt(); String c = b.readUtf(); int mode = b.readVarInt(), lv = b.readVarInt(); boolean fly = b.readBoolean();
        int n = Math.min(32, b.readVarInt()); String[] names = new String[n]; int[] ids = new int[n];
        for (int i = 0; i < n; i++) { names[i] = b.readUtf(); ids[i] = b.readVarInt(); }
        boolean radar = b.readBoolean(), pod = b.readBoolean(), blood = b.readBoolean();
        return new OpenBotMenuPacket(id, c, mode, lv, fly, names, ids, radar, pod, blood);
    }
    public static void handle(OpenBotMenuPacket m, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.xenowarriors.client.PacketScreens.openBotMenu(m));
        ctx.get().setPacketHandled(true);
    }
}
