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
    /** The Garage app: its state; buy ("<kind id>"); an upgrade ("<slot>|<engine|armor|nitro|paint|decal|guns>"); call it to you / park it ("<slot>"). */
    public static final int GARAGE_REQUEST = 6, GARAGE_BUY = 7, GARAGE_UPGRADE = 8, GARAGE_SUMMON = 9, GARAGE_PARK = 10;
    /** The Delivery app: its state; an order ("<catalogue index>"). */
    public static final int DELIVERY_REQUEST = 11, DELIVERY_ORDER = 12;
    /** The Home Key: its list; go to a base ("<base key>"); name one ("<base key>|<name>"). */
    public static final int HOMEKEY_REQUEST = 13, HOMEKEY_GO = 14, HOMEKEY_RENAME = 15;
    /** One of Komatsu's lessons at the Disco Dojo ("<which, from 0>"). */
    public static final int DOJO_LESSON = 16;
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
            case GARAGE_REQUEST -> com.xenowarriors.vehicle.Garage.sync(p);
            case GARAGE_BUY -> com.xenowarriors.vehicle.Garage.buy(p, m.arg);
            case GARAGE_UPGRADE -> com.xenowarriors.vehicle.Garage.upgrade(p, m.arg);
            case GARAGE_SUMMON -> com.xenowarriors.vehicle.Garage.summon(p, m.arg);
            case GARAGE_PARK -> com.xenowarriors.vehicle.Garage.park(p, m.arg);
            case DELIVERY_REQUEST -> com.xenowarriors.home.Deliveries.sync(p);
            case DELIVERY_ORDER -> com.xenowarriors.home.Deliveries.order(p, m.arg);
            case HOMEKEY_REQUEST -> com.xenowarriors.home.HomeKeys.sync(p);
            case HOMEKEY_GO -> com.xenowarriors.home.HomeKeys.go(p, m.arg);
            case HOMEKEY_RENAME -> com.xenowarriors.home.HomeKeys.rename(p, m.arg);
            case DOJO_LESSON -> com.xenowarriors.skill.ffr.DiscoTraining.start(p, m.arg);
            default -> {}
        }
        ctx.get().setPacketHandled(true);
    }
}
