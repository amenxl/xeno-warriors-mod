package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Player -> server: the newer phone apps. SPEAKER: play a song on the nearest Bluetooth speaker ("" stops it);
 * KF_ASK: ask Fox Girl for a delivery (Kusini's Farm app); KF_ACCEPT / KF_DECLINE: answer her call;
 * KF_REQUEST: the app's state. DOJO_PRACTICE: practise a Style of Life song at the Disco Dojo ("<id>|<level>").
 */
public record PhoneAppPacket(int action, String arg) {
    public static final int SPEAKER = 0, KF_ASK = 1, KF_ACCEPT = 2, KF_DECLINE = 3, KF_REQUEST = 4, DOJO_PRACTICE = 5;
    public static void encode(PhoneAppPacket m, FriendlyByteBuf b) { b.writeVarInt(m.action); b.writeUtf(m.arg, 200); }
    public static PhoneAppPacket decode(FriendlyByteBuf b) { return new PhoneAppPacket(b.readVarInt(), b.readUtf(200)); }
    public static void handle(PhoneAppPacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p != null) switch (m.action) {
            case SPEAKER -> com.xenowarriors.music.Speakers.fromPhone(p, m.arg);
            case KF_ASK -> com.xenowarriors.story.FoxGirlFarm.ask(p);
            case KF_ACCEPT -> com.xenowarriors.story.FoxGirlFarm.accept(p);
            case KF_DECLINE -> com.xenowarriors.story.FoxGirlFarm.decline(p);
            case KF_REQUEST -> com.xenowarriors.story.FoxGirlFarm.sync(p);
            case DOJO_PRACTICE -> com.xenowarriors.skill.ffr.DiscoDojo.practice(p, m.arg);
            default -> {}
        }
        ctx.get().setPacketHandled(true);
    }
}
