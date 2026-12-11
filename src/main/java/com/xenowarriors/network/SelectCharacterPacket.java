package com.xenowarriors.network;

import com.xenowarriors.character.CharacterManager;
import com.xenowarriors.character.CharacterType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: "I picked this character." */
public record SelectCharacterPacket(CharacterType type) {
    public static void encode(SelectCharacterPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.type);
    }

    public static SelectCharacterPacket decode(FriendlyByteBuf buf) {
        return new SelectCharacterPacket(buf.readEnum(CharacterType.class));
    }

    public static void handle(SelectCharacterPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player == null) return;
        if (msg.type != com.xenowarriors.bot.SwitchQueue.queued(player)) com.xenowarriors.bot.SwitchQueue.clear(player);   // (picking someone else forgets a queued switch)
        select(player, msg.type);
    }

    /** Switch this player to a character (with every check: combat, season, bots, fusion, someone else playing them, busy off duty). */
    public static void select(ServerPlayer player, CharacterType type) { select(player, type, false); }

    /** ignoreBusy: (a story mission borrowing a busy character) they're switched to without the off-duty queue - and keep what they were doing, to go back to after. */
    public static void select(ServerPlayer player, CharacterType type, boolean ignoreBusy) {
        SelectCharacterPacket msg = new SelectCharacterPacket(type);
        if (msg.type == CharacterType.NONE || msg.type == CharacterType.YOU) return;   // (You characters go through their slots screen)
        CharacterType now = com.xenowarriors.character.ModCapabilities.getType(player);
        if (now == msg.type) {                // picked who they already are: nothing changes (re-picking used to reset every cooldown, even mid-fight)
            CharacterManager.syncToTrackingAndSelf(player);
            return;
        }
        String blocked = now == CharacterType.NONE ? null : CharacterManager.switchBlocked(player);   // (no one yet: always pick)
        if (blocked != null) {                // (a Tower floor, a Journey, down, a duel, a boss fight, in combat...)
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(blocked).withStyle(net.minecraft.ChatFormatting.RED), true);
            return;
        }
        if (!com.xenowarriors.character.Seasons.unlocked(player.server, msg.type.season())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("Season " + msg.type.season() + " content is locked").withStyle(net.minecraft.ChatFormatting.RED), true);
            return;
        }
        String story = com.xenowarriors.story.Story.lockReason(player, msg.type);
        if (story != null) {                  // story mode: your own character, or someone you've bonded with enough
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(story).withStyle(net.minecraft.ChatFormatting.RED), true);
            return;
        }
        for (var b : com.xenowarriors.bot.PartyBots.bots(player)) if (b.character() == msg.type) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(msg.type.getDisplayName().getString() + " is your bot teammate right now - dismiss them first").withStyle(net.minecraft.ChatFormatting.RED), true);
            ModNetwork.sendToPlayer(new OpenSelectScreenPacket(), player);
            return;
        }
        // Ai-oni and Rhalix never share a party - a party bot counts too (adding the bot is refused the same way)
        if (msg.type == CharacterType.AIONI || msg.type == CharacterType.RHALIX) {
            CharacterType never = msg.type == CharacterType.AIONI ? CharacterType.RHALIX : CharacterType.AIONI;
            for (ServerPlayer m : com.xenowarriors.party.Parties.members(player))
                for (var b : com.xenowarriors.bot.PartyBots.bots(m)) if (b.character() == never) {
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal("Ai-oni and Rhalix can never be in the same party - " + never.getDisplayName().getString() + " is a bot teammate (dismiss them first)").withStyle(net.minecraft.ChatFormatting.RED), true);
                    ModNetwork.sendToPlayer(new OpenSelectScreenPacket(), player);
                    return;
                }
        }
        if (msg.type.getId().equals(com.xenowarriors.compat.DmzFusion.fusedChar(player))) {   // (it would come back as a bot when the fusion ends: two of them)
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("You're fused with " + msg.type.getDisplayName().getString() + " right now - wait for the fusion to end").withStyle(net.minecraft.ChatFormatting.RED), true);
            ModNetwork.sendToPlayer(new OpenSelectScreenPacket(), player);
            return;
        }
        if (now != CharacterType.NONE && !ignoreBusy && !com.xenowarriors.character.CharacterLock.freePick(player)) {                        // busy off duty: a strong bond takes them off it, otherwise it's queued
            String busy = com.xenowarriors.bot.SwitchQueue.check(player, msg.type);
            if (busy != null) { player.displayClientMessage(net.minecraft.network.chat.Component.literal(busy).withStyle(net.minecraft.ChatFormatting.GOLD), false); return; }
        }
        ServerPlayer other = com.xenowarriors.character.CharacterLock.takenBy(player, msg.type);
        if (other != null) {
            if (com.xenowarriors.character.CharacterLock.anyFree(player)) {
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(other.getGameProfile().getName() + " is already playing " + msg.type.getDisplayName().getString() + " - pick someone else!").withStyle(net.minecraft.ChatFormatting.RED), false);
                ModNetwork.sendToPlayer(new OpenSelectScreenPacket(), player);
                return;
            }
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("Every character is taken, so you can double up with " + other.getGameProfile().getName() + ".").withStyle(net.minecraft.ChatFormatting.YELLOW), false);
        }
        CharacterManager.setCharacter(player, msg.type);
    }
}
