package com.xenowarriors.network;

import com.xenowarriors.item.PhoneCalls;
import com.xenowarriors.item.PhoneItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Client -> server from the phone screen: 0 = call this player, 1 = hang up, 2 = pretend call (talk to nobody),
 * 3 = open the Teammates page, 4 = ring a busy teammate (the character is in the UUID's low bits: its ordinal),
 * 5 = call a faction for backup (its Faction ordinal in the UUID's low bits), 6 = open the Side Missions app,
 * 7 = start a side mission (its index in StoryDefs.SIDES in the UUID's low bits).
 */
public record PhoneActionPacket(int action, UUID target) {
    public static void encode(PhoneActionPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.action);
        buf.writeUUID(m.target);
    }

    public static PhoneActionPacket decode(FriendlyByteBuf buf) {
        return new PhoneActionPacket(buf.readVarInt(), buf.readUUID());
    }

    public static void handle(PhoneActionPacket m, Supplier<NetworkEvent.Context> ctx) {
        var p = ctx.get().getSender();
        if (p == null) return;
        switch (m.action) {
            case 0 -> { if (com.xenowarriors.item.PhoneBattery.use(p, com.xenowarriors.item.PhoneBattery.CALL)) PhoneCalls.call(p, m.target); }
            case 1 -> PhoneCalls.hangUp(p);
            case 2 -> {
                boolean on = !PhoneItem.onCall(p);
                PhoneCalls.setOnCall(p, on);
                p.displayClientMessage(net.minecraft.network.chat.Component.literal(on ? "📞 On a call... (right-click to hang up)" : "Call ended")
                        .withStyle(on ? net.minecraft.ChatFormatting.AQUA : net.minecraft.ChatFormatting.GRAY), true);
            }
            case 3 -> { if (com.xenowarriors.item.PhoneBattery.use(p, com.xenowarriors.item.PhoneBattery.OPEN)) com.xenowarriors.bot.BotCalls.open(p); }
            case 4 -> {
                long o = m.target.getLeastSignificantBits();
                var all = com.xenowarriors.character.CharacterType.values();
                if (o >= 0 && o < all.length && com.xenowarriors.item.PhoneBattery.use(p, com.xenowarriors.item.PhoneBattery.CALL)) com.xenowarriors.bot.BotCalls.call(p, all[(int) o]);
            }
            case 5 -> {
                long f = m.target.getLeastSignificantBits();
                var all = com.xenowarriors.faction.Faction.values();
                if (f >= 0 && f < all.length) {
                    var fa = all[(int) f];
                    if (com.xenowarriors.faction.FactionBackup.why(p, fa) != null) com.xenowarriors.faction.FactionBackup.call(p, fa);   // (it says why not - no battery spent)
                    else if (com.xenowarriors.item.PhoneBattery.use(p, com.xenowarriors.item.PhoneBattery.BACKUP)) com.xenowarriors.faction.FactionBackup.call(p, fa);
                }
            }
            case 6 -> { if (com.xenowarriors.item.PhoneBattery.use(p, com.xenowarriors.item.PhoneBattery.OPEN)) ModNetwork.sendToPlayer(com.xenowarriors.story.StorySides.phoneList(p), p); }   // (the Side Missions app)
            case 8 -> ModNetwork.sendToPlayer(com.xenowarriors.story.StorySides.phoneList(p), p);   // (the home screen's notification: free)
            case 7 -> {                                                                    // (start a side mission: its index in the app's list)
                long i = m.target.getLeastSignificantBits();
                var keys = new java.util.ArrayList<>(com.xenowarriors.story.StoryDefs.SIDES.keySet());
                if (i >= 0 && i < keys.size()) {
                    String why = com.xenowarriors.story.StorySides.phoneStart(p, keys.get((int) i));
                    if (why != null) p.displayClientMessage(net.minecraft.network.chat.Component.literal(why).withStyle(net.minecraft.ChatFormatting.RED), true);
                } else if (i >= keys.size()) {                                              // (a faction's job, listed after the story's side missions)
                    String why = com.xenowarriors.faction.FactionRequests.take(p, (int) (i - keys.size()));
                    if (why != null) p.displayClientMessage(net.minecraft.network.chat.Component.literal(why).withStyle(net.minecraft.ChatFormatting.RED), true);
                }
            }
            default -> {}
        }
        ctx.get().setPacketHandled(true);
    }
}
